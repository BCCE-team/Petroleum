import json
from itertools import combinations
from pathlib import Path
import unittest
import re

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'source-shared/src/main/resources/assets/buildcraftpetroleum'
LAYOUT = json.loads((ROOT / 'scripts/data/atmospheric_distiller_layout.json').read_text())


def rotate(x, z, turns):
    for _ in range(turns):
        x, z = 3 - z, x
    return x, z


class AtmosphericDistillerResources(unittest.TestCase):
    def test_exact_model_and_block_states(self):
        states = json.loads((ASSETS / 'blockstates/atmospheric_distiller_part.json').read_text())['variants']
        self.assertEqual(len(states), 1152)
        models = ASSETS / 'models/block/atmospheric_distiller'
        self.assertEqual(len(list(models.glob('part_*.json'))), 129)
        faces = fragments = 0
        for part in LAYOUT['parts']:
            index = part['part']
            x, y, z = part['pos']
            self.assertEqual(index, x + z * 4 + y * 16)
            model = json.loads((models / f'part_{index:03d}.json').read_text())
            self.assertEqual(bool(model['elements']), part['has_visible_geometry'])
            fragments += len(model['elements'])
            for element in model['elements']:
                self.assertTrue(all(0 <= a < b <= 16 for a, b in zip(element['from'], element['to'])))
                for face in element['faces'].values():
                    self.assertTrue(all(0 <= value <= 16 for value in face['uv']))
                    self.assertEqual(face['texture'], '#atlas')
                    faces += 1
            for turns, facing in enumerate(('north', 'east', 'south', 'west')):
                for lit in ('false', 'true'):
                    state = states[f'facing={facing},lit={lit},part={index}']
                    self.assertEqual(state['model'], part['model'] + ('_active' if index == 17 and lit == 'true' else ''))
                    self.assertEqual(state.get('y', 0), 90 * turns)
        self.assertEqual((fragments, faces), (653, 2478))
        for index in range(128,144):
            for facing in ('north','east','south','west'):
                for lit in ('false','true'):
                    self.assertEqual(states[f'facing={facing},lit={lit},part={index}']['model'],
                                     'buildcraftpetroleum:block/atmospheric_distiller/part_127')

    def test_all_shared_part_states_have_safe_shapes(self):
        # Forge bakes shape caches for every declared state, including unused distiller parts 128..143.
        shared = ROOT / 'source-shared/src/main/java/buildcraft/petroleum'
        block = (shared / 'AtmosphericDistillerBlock.java').read_text()
        self.assertIn('Math.max(MachineLayout.DISTILLER.count, MachineLayout.CRACKER.count)', block)
        for name, count in (('AtmosphericDistillerShapes', 128), ('CrackingUnitShapes', 144)):
            source = (shared / f'{name}.java').read_text()
            guard = 'if (part < 0 || part >= BOXES.length) return Shapes.empty();'
            self.assertIn(guard, source)
            self.assertLess(source.index(guard), source.index('CACHE[turns][part]'))
            self.assertLess(source.index(guard), source.index('BOXES[part]'))
            self.assertEqual(len(re.findall(r'\{([^{}]*)\},\s*// (\d+)', source)), count)

    def test_port_centers_and_separation_every_rotation(self):
        ports = LAYOUT['port_positions']
        self.assertEqual([port['part'] for port in ports], [8, 43, 56, 75, 88, 107, 1])
        self.assertEqual([port['mode'] for port in ports], ['input'] + ['output'] * 5 + ['energy_input'])
        for p in ports:
            x, y, z = p['center']
            if p['mode'] == 'energy_input':
                self.assertEqual((x, y, z), (24, 8, 0))
            else:
                self.assertEqual((y % 16, z % 16), (8, 8))
                self.assertIn(x, (0, 64))
            part = LAYOUT['parts'][p['part']]
            self.assertEqual(part['pos'], p['block'])
            # Exact 8×8 mouth in collision geometry, reaching the pipe-adjacent boundary.
            mouth = {'west':[0,4,4,3,12,12], 'east':[13,4,4,16,12,12], 'north':[4,4,0,12,12,3]}[p['side']]
            self.assertIn(mouth, part['suggested_collision_boxes_0_to_16'])
        for turns in range(4):
            rotated = []
            for p in ports:
                x, y, z = p['pipe_block']
                x, z = rotate(x, z, turns)
                rotated.append((x, y, z))
            for a, b in combinations(rotated, 2):
                self.assertGreaterEqual(sum(abs(i-j) for i, j in zip(a, b)), 2)

    def test_active_terminal_changes_only_texture_coordinates(self):
        models = ASSETS / 'models/block/atmospheric_distiller'
        idle = json.loads((models / 'part_017.json').read_text())
        active = json.loads((models / 'part_017_active.json').read_text())
        self.assertEqual(idle.keys(), active.keys())
        self.assertEqual(len(idle['elements']), len(active['elements']))
        changes = 0
        for a,b in zip(idle['elements'],active['elements']):
            self.assertEqual({k:v for k,v in a.items() if k != 'faces'}, {k:v for k,v in b.items() if k != 'faces'})
            self.assertEqual(a['faces'].keys(), b['faces'].keys())
            for side in a['faces']:
                x,y = a['faces'][side],b['faces'][side]
                self.assertEqual(x['texture'], y['texture'])
                if x['uv'] != y['uv']:
                    self.assertEqual(side,'north')
                    changes += 1
        self.assertEqual(changes,2)

    def test_collision_table_matches_export(self):
        shape_source = ROOT / 'source-shared/src/main/java/buildcraft/petroleum/AtmosphericDistillerShapes.java'
        rows = re.findall(r'\{([^{}]*)\},\s*// (\d+)', shape_source.read_text())
        self.assertEqual(len(rows), 128)
        for nums, idx in rows:
            actual = [float(v) for v in re.findall(r'-?\d+(?:\.\d+)?', nums)]
            expected = [v for box in LAYOUT['parts'][int(idx)]['suggested_collision_boxes_0_to_16'] for v in box]
            self.assertEqual(actual, expected)


if __name__ == '__main__':
    unittest.main()
