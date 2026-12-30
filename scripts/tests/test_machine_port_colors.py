"""Port colors must match the hardware endpoints without altering any other pixels."""
import hashlib
import json
import math
from pathlib import Path
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from recolor_machine_ports import (
    ASSETS, DARK_THRESHOLD, MACHINES, PALETTES, atlas_path, brightness, colored,
    decode_png, get_masks, pixel, recolor, role,
)

# Original RGBA8 bytes outside the selected UV masks, taken before recoloring.
# The hashes deliberately exclude the selected ports, so material refinements
# cannot silently change the screen, frame, tank, pipe artwork, or other parts.
ORIGINAL_UNTOUCHED = {
    'atmospheric_distiller': '2ed03dbc477d2afadbb93dd47b68fb3c9c01e90ca52dccdfb2813240bfd82f8e',
    'cracking_unit': 'ece8644501ad0e8349fabc1d25bcac243a4aab341a8a06018f6b6d39e578c5bd',
    'polymerization_unit': '80ece2c5f94c03f61a64ae2a12383da9c1e59bddbb039282b6f56d2c1e787929',
}
FOOTPRINT = {
    'atmospheric_distiller': {'copper': 808, 'gold': 356},
    'cracking_unit': {'copper': 756, 'gold': 266},
    'polymerization_unit': {'copper': 576, 'gold': 286},
}
# machine: (physical part, exterior face, expected material)
ENDPOINTS = {
    'atmospheric_distiller': [(8,'west','copper'), (43,'east','copper'), (56,'west','copper'),
                              (75,'east','copper'), (88,'west','copper'), (107,'east','copper'),
                              (1,'north','gold')],
    'cracking_unit': [(3,'north','copper'), (11,'east','copper'), (21,'south','copper'), (6,'west','gold')],
    'polymerization_unit': [(5,'west','copper'), (9,'east','copper'), (12,'south','gold')],
}


def covered(face, size):
    x,y,X,Y = (v*n/16 for v,n in zip(face['uv'], size*2))
    return {(a,b)
            for a in range(math.floor(min(x,X)+1e-5),math.ceil(max(x,X)-1e-5))
            for b in range(math.floor(min(y,Y)+1e-5),math.ceil(max(y,Y)-1e-5))}


def outside_hash(rows, size, mask):
    raw = b''.join(rows)
    indices = sorted((y*size[0]+x)*4 for x,y in mask)
    digest = hashlib.sha256()
    previous = 0
    for start in indices:
        digest.update(raw[previous:start])
        previous = start+4
    digest.update(raw[previous:])
    return digest.hexdigest()


class MachinePortColorsTest(unittest.TestCase):
    def test_exact_footprints_color_and_unrelated_pixels(self):
        for machine in MACHINES:
            with self.subTest(machine=machine):
                size, rows, _ = decode_png(atlas_path(machine).read_bytes())
                masks, other = get_masks(machine, size)
                self.assertEqual({k:len(v) for k,v in masks.items()}, FOOTPRINT[machine])
                for name, mask in masks.items():
                    self.assertFalse(mask & other)
                    metal = [pixel(rows, p) for p in mask if brightness(pixel(rows, p)) >= DARK_THRESHOLD]
                    self.assertGreater(len(metal), len(mask)*.7)
                    self.assertTrue(all(colored(p, PALETTES[name]) for p in metal))
                    self.assertGreater(len({p[:3] for p in metal}), 5 if machine=='cracking_unit' else 8, 'flat recolor lost metal detail')
                    self.assertEqual(recolor(rows, mask, PALETTES[name]), 0, 'not idempotent')
                selected = set().union(*masks.values())
                self.assertEqual(outside_hash(rows, size, selected), ORIGINAL_UNTOUCHED[machine])
                models = ASSETS/'models/block'/machine
                for path in models.glob('*_active.json'):
                    for e in json.loads(path.read_text())['elements']:
                        for f in e['faces'].values():
                            if f['texture'] in ('#atlas','#all'):
                                self.assertFalse(covered(f,size) & selected, 'active display or housing recolored')
                for part, side, expected in ENDPOINTS[machine]:
                    axis, bound = {'north':(2,0), 'south':(2,16), 'west':(0,0), 'east':(0,16)}[side]
                    model = json.loads((models/f'part_{part:03}.json').read_text())
                    front = set()
                    for index, e in enumerate(model['elements']):
                        if (role(machine,part,index,e) == expected
                            and e['from' if bound == 0 else 'to'][axis] == bound
                            and side in e['faces']):
                            front.update(covered(e['faces'][side],size))
                    self.assertTrue(front, (machine, part, side))
                    self.assertTrue(front <= masks[expected], (machine, part, side))
                    metal = [pixel(rows,p) for p in front if brightness(pixel(rows,p)) >= DARK_THRESHOLD]
                    self.assertGreater(len(metal), len(front)*.5)
                    self.assertTrue(all(colored(p,PALETTES[expected]) for p in metal))

    def test_dark_bore_alpha_shading_and_idempotence(self):
        source = [(15,20,19,255),(255,255,255,0),(90,100,95,255),
                  (130,140,135,255),(160,170,165,255)]
        rows = [bytearray(c for p in source for c in p)]
        mask = {(x,0) for x in range(len(source))}
        for palette in PALETTES.values():
            rows = [bytearray(c for p in source for c in p)]
            self.assertEqual(recolor(rows,mask,palette),3)
            self.assertEqual(pixel(rows,(0,0)),source[0])
            self.assertEqual(pixel(rows,(1,0)),source[1])
            self.assertEqual(pixel(rows,(3,0)),palette+(255,))
            self.assertLess(brightness(pixel(rows,(2,0))),brightness(pixel(rows,(3,0))))
            self.assertLess(brightness(pixel(rows,(3,0))),brightness(pixel(rows,(4,0))))
            self.assertEqual(recolor(rows,mask,palette),0)


if __name__ == '__main__':
    unittest.main()
