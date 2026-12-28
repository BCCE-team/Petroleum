"""Resource, coordinate and effective-loader regression checks for the rectangular cracker."""
import json
import math
import re
import struct
import sys
import unittest
from pathlib import Path

sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers

ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHARED=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
LAYOUT=json.loads((ROOT/'scripts/data/cracking_unit_layout.json').read_text())
DIRECTIONS=('north','east','south','west')
def rotate_cell(x,z,turns):
    return [(x,z),(2-z,x),(5-x,2-z),(z,5-x)][turns]
def rotate_point(x,z,turns):
    return [(x,z),(3-z,x),(6-x,3-z),(z,6-x)][turns]

class CrackingUnitTest(unittest.TestCase):
    def test_model_and_collision(self):
        self.assertEqual(LAYOUT['size_xyz'],[6,8,3])
        self.assertEqual(len(LAYOUT['parts']),144)
        variants=json.loads((ASSETS/'blockstates/cracking_unit_part.json').read_text())['variants']
        self.assertEqual(len(variants),144*4*2)
        table=re.findall(r'\{([^{}]*)\},\s*// (\d+)',(SHARED/'CrackingUnitShapes.java').read_text())
        self.assertEqual(len(table),144)
        total_faces=0
        for key,p in LAYOUT['parts'].items():
            x,y,z=p['position_xyz'];part=x+6*z+18*y
            self.assertEqual(key,f'part_{part:03}')
            nums=next(n for n,idx in table if int(idx)==part)
            self.assertEqual([float(v) for v in re.findall(r'-?\d+(?:\.\d+)?',nums)],
                             [v for box in p['collision'] for v in box['from']+box['to']])
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'{key}.json').read_text())
            self.assertEqual(model['textures']['all'],'buildcraftpetroleum:block/cracking_unit')
            for e in model['elements']:
                self.assertTrue(all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])))
                self.assertGreaterEqual(len(e['faces']),1)
                self.assertIn({'from':e['from'],'to':e['to']},p['collision'])
                for face in e['faces'].values():
                    u,v,U,V=face['uv'];self.assertTrue(0<=u<U<=16 and 0<=v<V<=16)
                    total_faces+=1
            for turn,d in enumerate(DIRECTIONS):
                for lit in ('false','true'):
                    item=variants[f'facing={d},lit={lit},part={part}']
                    self.assertEqual(item['model'],p['model']+('_active' if part==37 and lit=='true' else ''))
                    self.assertEqual(item.get('y',0),90*turn)
        self.assertGreater(total_faces,1000)


    def test_reactor_supports(self):
        elements={}
        for p in LAYOUT['parts'].values():
            offset=[16*n for n in p['position_xyz']]
            key=p['model'].rsplit('/',1)[1]
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'{key}.json').read_text())
            for e in model['elements']:
                full=tuple(tuple(a+b for a,b in zip(e[k],offset)) for k in ('from','to'))
                elements.setdefault(e.get('name',''),[]).append(full)
        def bounds(fragments):
            return tuple(tuple(f(b[i][axis] for b in fragments) for axis in range(3)) for i,f in enumerate((min,max)))
        legs={k:v for k,v in elements.items() if k.startswith('Support leg (')}
        head=bounds(elements['Lower head core'])
        self.assertEqual(len(legs),4)
        footprints=set()
        for fragments in legs.values():
            low,high=bounds(fragments)
            self.assertEqual(low[1],8)
            self.assertEqual(high[1],21.25)
            for axis in (0,2):
                self.assertEqual(high[axis]-low[axis],4)
                self.assertTrue(head[0][axis]<=low[axis]<high[axis]<=head[1][axis])
            self.assertAlmostEqual(sum(math.prod(b-a for a,b in zip(*box)) for box in fragments),4*4*13.25)
            footprints.add((low[0],low[2]))
        self.assertEqual(len(footprints),4)
        # Front/rear/side fluid mouths share the exact vertical axis of the tank.
        center=tuple((a+b)/2 for a,b in zip(*head))
        for port in LAYOUT['ports']:
            if port['kind']=='mj_input': continue
            x,y,z=port['center_xyz_model_pixels']
            self.assertEqual(y,8)
            if port['side']=='east':self.assertEqual(z,center[2])
            else:self.assertEqual(x,center[0])
        furnace=bounds(elements['Lower combustion chamber'])
        self.assertEqual(furnace,((7,8,10),(29,15,41)))
        self.assertEqual(bounds(elements['Upper refractory core']),((12,43,19),(28,55,40)))
        self.assertGreater(head[1][0]-head[0][0],25)
        self.assertEqual(head[1][2]-head[0][2],26)

    def test_upper_pipe_connection(self):
        elements={}
        for p in LAYOUT['parts'].values():
            offset=[16*n for n in p['position_xyz']]
            key=p['model'].rsplit('/',1)[1]
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'{key}.json').read_text())
            for e in model['elements']:
                name=e.get('name','')
                self.assertNotIn(name,('Pressure housing','Pressure readout'))
                box=tuple(tuple(a+b for a,b in zip(e[k],offset)) for k in ('from','to'))
                elements.setdefault(name,[]).append(box)
        def bounds(name):
            boxes=elements[name]
            return tuple(tuple(f(b[i][axis] for b in boxes) for axis in range(3)) for i,f in enumerate((min,max)))
        riser,elbow,pipe,end,body=[bounds(n) for n in (
            'Fuel riser','Top elbow','Overhead raw vapor pipe','Elbow to vessel','Vapor section core')]
        self.assertEqual(riser[1][1],elbow[0][1])
        for axis in (0,2):
            self.assertEqual((riser[0][axis],riser[1][axis]),(elbow[0][axis],elbow[1][axis]))
        for a,b in ((elbow,pipe),(pipe,end)):
            self.assertEqual(a[1][0],b[0][0])
            for axis in (1,2):
                self.assertEqual((a[0][axis],a[1][axis]),(b[0][axis],b[1][axis]))
        self.assertLess(end[0][0],body[0][0])
        self.assertGreater(end[1][0],body[0][0])
        self.assertLess(body[0][2],end[0][2])
        self.assertLess(end[1][2],body[1][2])

    def test_rotated_parts_and_ports(self):
        ports=LAYOUT['ports']
        self.assertEqual([(p['kind'],p['side']) for p in ports],
            [('fluid_input','north'),('fluid_output','east'),('mj_input','west'),('secondary_fluid_output','south')])
        self.assertEqual([x+6*z+18*y for x,y,z in (p['part_xyz'] for p in ports)],[3,11,6,15])
        self.assertEqual({p['center_xyz_model_pixels'][1] for p in ports},{8})
        # The block adapter and geometry must agree; the old upper and rear ports are gone.
        java=(SHARED/'MachineLayout.java').read_text()
        self.assertIn('CRACKER(6,3,8,6,3,37)',java)
        self.assertIn('case 3 -> Direction.NORTH; case 11 -> Direction.EAST; case 15 -> Direction.SOUTH;',java)
        self.assertIn('this==CRACKER ? Direction.WEST : Direction.NORTH',java)
        delta={'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}
        for p in ports:
            x,y,z=p['part_xyz'];part=LAYOUT['parts'][f'part_{x+6*z+18*y:03}']
            ax=0 if p['side'] in ('east','west') else 2
            bound=0 if p['side'] in ('north','west') else 16
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'part_{x+6*z+18*y:03}.json').read_text())
            mouth=[b for b in model['elements'] if b.get('name','').startswith('Flange rim') and b['from' if bound==0 else 'to'][ax]==bound]
            # The pipe's free 5x5 opening is not blocked by the foundation, deck or another part.
            across=[k for k in range(3) if k!=ax]
            for box in part['collision']:
                if box['from' if bound==0 else 'to'][ax]!=bound:continue
                self.assertFalse(all(min(box['to'][k],10.5)>max(box['from'][k],5.5) for k in across),box)

            self.assertEqual(len(mouth),4)
            for k in range(3):
                if k==ax:continue
                self.assertEqual(min(b['from'][k] for b in mouth),4)
                self.assertEqual(max(b['to'][k] for b in mouth),12)
        for t in range(4):
            w,d=(6,3) if t%2==0 else (3,6)
            cells={(*rotate_cell(x,z,t),y) for y in range(8) for z in range(3) for x in range(6)}
            self.assertEqual(cells,{(x,z,y) for y in range(8) for z in range(d) for x in range(w)})
            external=[]
            for p in ports:
                x,y,z=p['part_xyz'];rx,rz=rotate_cell(x,z,t)
                side=DIRECTIONS[(DIRECTIONS.index(p['side'])+t)%4];dx,dz=delta[side]
                xx,zz=rx+dx,rz+dz
                self.assertFalse(0<=xx<w and 0<=zz<d)
                external.append((xx,y,zz))
                cx,cy,cz=[v/16 for v in p['center_xyz_model_pixels']]
                tx,tz=rotate_point(cx,cz,t)
                self.assertTrue(math.isclose(tx,rx+(.0 if side=='west' else 1. if side=='east' else .5)))
                self.assertTrue(math.isclose(tz,rz+(.0 if side=='north' else 1. if side=='south' else .5)))
                self.assertEqual(cy,y+.5)
            self.assertEqual(len(set(external)),4)

    def test_floor_pipe_risers(self):
        elements={}
        for p in LAYOUT['parts'].values():
            offset=[16*n for n in p['position_xyz']]
            key=p['model'].rsplit('/',1)[1]
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'{key}.json').read_text())
            for e in model['elements']:
                box=tuple(tuple(a+b for a,b in zip(e[k],offset)) for k in ('from','to'))
                elements.setdefault(e.get('name',''),[]).append(box)
        def bounds(name):
            boxes=elements[name]
            return tuple(tuple(f(b[i][axis] for b in boxes) for axis in range(3)) for i,f in enumerate((min,max)))
        expected={
            'Feed internal riser':((53.5,5.5,14),(58.5,17.25,19)),
            'Main outlet internal riser':((65.5,5.5,21.5),(70.5,17.25,26.5)),
            'Secondary outlet internal riser':((53.5,5.5,29),(58.5,17.25,34)),
            'MJ inlet internal riser':((3,5.5,21.5),(8,22,26.5))}
        sleeves=[b for name,boxes in elements.items() if name.startswith('Sleeve ') for b in boxes]
        platform=[b for name,boxes in elements.items() if name.startswith(('Steel foundation','Tread deck')) for b in boxes]
        def overlap(a,b):
            return all(min(a[1][k],b[1][k])>max(a[0][k],b[0][k])+1e-8 for k in range(3))
        for name,box in expected.items():
            self.assertEqual(bounds(name),box)
            self.assertFalse(any(overlap(box,p) for p in platform))
            if name=='MJ inlet internal riser':
                self.assertTrue(overlap(box,((7,8,10),(29,15,41))))
            else:
                nozzle=bounds('Bottom nozzle east' if name=='Main outlet internal riser' else 'Bottom nozzle core')
                self.assertTrue(overlap(box,nozzle))
            self.assertTrue(any(any(abs(s[1][axis]-box[0][axis])<1e-8 or abs(s[0][axis]-box[1][axis])<1e-8 for axis in (0,2)) and
                all(min(s[1][k],box[1][k])>=max(s[0][k],box[0][k]) for k in range(3)) for s in sleeves))
        for sleeve in sleeves:
            self.assertTrue(5.5<=sleeve[0][1]<sleeve[1][1]<=10.5)
            self.assertFalse(any(overlap(sleeve,p) for p in platform))

    def test_preview_and_menu_integration(self):
        mesh=(ASSETS/'preview/cracking_unit.mesh').read_bytes()
        self.assertEqual(len(mesh)%80,0);self.assertGreater(len(mesh),80*600)
        for quad in struct.iter_unpack('>20f',mesh):
            for i in range(0,20,5):
                x,y,z,u,v=quad[i:i+5];self.assertTrue(all(map(math.isfinite,(x,y,z,u,v))))
                self.assertTrue(0<=x<=6 and 0<=y<=8 and 0<=z<=3 and 0<=u<=1 and 0<=v<=1)
            a,b,c=(quad[i:i+3] for i in (0,5,10))
            ab=[b[i]-a[i] for i in range(3)];ac=[c[i]-a[i] for i in range(3)]
            self.assertGreater(sum((ab[(i+1)%3]*ac[(i+2)%3]-ab[(i+2)%3]*ac[(i+1)%3])**2 for i in range(3)),0)
        construction=(SHARED/'DistillerConstruction.java').read_text()
        self.assertLess(construction.index('Search large=search'),construction.index('Search small=search'))
        self.assertIn('if(large.ambiguous()) return null',construction)
        self.assertIn('Search large=search(level,clicked,MachineLayout.CRACKER,facing)',construction)
        self.assertIn('Search small=search(level,clicked,MachineLayout.DISTILLER,facing)',construction)
        self.assertIn('if(hitKind==null||player.isShiftKeyDown())',construction)
        block=(SHARED/'AtmosphericDistillerBlock.java').read_text()
        self.assertIn('state.getValue(PART) != layout.energyPart',block)
        self.assertIn('CrackingUnitProcessing.tick',block)
        self.assertIn('CrackingUnitShapes.shape',block)
        self.assertIn('Math.max(MachineLayout.DISTILLER.count, MachineLayout.CRACKER.count)',block)
        self.assertIn('facesPort(state, side, kind.energySide())',block)
        self.assertIn('for part in range(144)',(ROOT/'scripts/verify_jar.py').read_text())
        self.assertIn('extends ProtectedMultiblockBlock',block)
        storage=(SHARED/'DistillerStorage.java').read_text()
        self.assertIn('==layout.energyPart?MJ_CAPACITY:0',storage)
        self.assertIn('!input() || candidate==Fluids.EMPTY',storage)

    def test_every_effective_loader_and_renderer(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    for layer in reversed(layers(target,row)):
                        p=layer/'src/main/java/buildcraft/petroleum'/f'{name}.java'
                        if p.is_file():return p.read_text()
                    self.fail(f'{target} missing {name}')
                platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
                self.assertIn('cracking_unit_part',source(platform+'Distiller'))
                self.assertIn('MachineLayout.CRACKER',source(platform+'Distiller'))
                self.assertIn('cracker',source(platform+'DistillerPorts'))
                self.assertIn('isFluidPort',source(platform+'DistillerPorts'))
                renderer='DistillerPreviewRenderer' if row['source.family']=='old' or row['deps.minecraft']=='1.21.1' else 'DistillerGhostModern'
                rs=source(renderer)
                self.assertIn('CRACKER',rs)
                self.assertIn('rotateX',rs)
                self.assertIn('rotateZ',rs)
                self.assertIn('worldDepth(facing)',rs)
                self.assertIn('DistillerPreviewMesh.vertices(layout)',rs)

if __name__=='__main__':unittest.main()
