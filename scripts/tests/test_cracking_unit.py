"""Exact redesigned 6×4×6 cracker: model, collision, ports, preview and every target."""
import json,math,re,struct,sys,unittest,collections
from pathlib import Path
from itertools import product
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from export_polymerization_unit import export
from export_cracking_unit import SIZE
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHARED=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
LAYOUT=json.loads((ROOT/'scripts/data/cracking_unit_layout.json').read_text())
MODEL=json.loads((ROOT/'scripts/data/cracking_unit.bbmodel').read_text())
DIRECTIONS=('north','east','south','west')
def rotate_cell(x,z,t):return [(x,z),(3-z,x),(5-x,3-z),(z,5-x)][t]
def rotate_point(x,z,t):return [(x,z),(4-z,x),(6-x,4-z),(z,6-x)][t]
def adjacent(p):
 x,y,z=p
 return ((x+1,y,z),(x-1,y,z),(x,y+1,z),(x,y-1,z),(x,y,z+1),(x,y,z-1))
def voxels(lo,hi):
 return product(*(range(a,b) for a,b in zip(lo,hi)))
def connected(points):
 points=set(points)
 if not points:return False
 q=[points.pop()]
 while q:
  for n in adjacent(q.pop()):
   if n in points:points.remove(n);q.append(n)
 return not points

class CrackingUnitTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.parts,cls.collision,cls.mesh,cls.occupied,cls.exposed=export(MODEL,SIZE)
        cls.owners={}
        for e in MODEL['elements']:
            for p in voxels(e['from'],e['to']):
                if p in cls.owners:raise AssertionError(('intersection',e['name'],cls.owners[p]))
                cls.owners[p]=e['name']

    def test_exact_model_and_collision(self):
        self.assertEqual(LAYOUT['size_xyz'],[6,6,4])
        self.assertEqual(LAYOUT['size_xzy'],[6,4,6])
        self.assertEqual(len(LAYOUT['parts']),144)
        self.assertEqual((len(self.occupied),len(self.exposed),sum(map(len,self.parts)),sum(map(len,self.collision))),(244420,57920,3194,1165))
        self.assertEqual(set(self.owners),self.occupied)
        self.assertTrue(connected(self.occupied))
        self.assertFalse(any('ladder' in n.lower() for n in self.owners.values()))
        variants=json.loads((ASSETS/'blockstates/cracking_unit_part.json').read_text())['variants']
        self.assertEqual(len(variants),168*8)
        table=re.findall(r'\{([^{}]*)\},\s*// (\d+)',(SHARED/'CrackingUnitShapes.java').read_text())
        self.assertEqual(len(table),144)
        collision=set()
        for key,p in LAYOUT['parts'].items():
            x,y,z=p['position_xyz'];part=x+6*z+24*y
            self.assertEqual(key,f'part_{part:03}')
            self.assertEqual(self.collision[part],[tuple(b['from']+b['to']) for b in p['collision']])
            nums=next(n for n,idx in table if int(idx)==part)
            self.assertEqual([int(v) for v in re.findall(r'\d+',nums)],[v for box in self.collision[part] for v in box])
            model=json.loads((ASSETS/'models/block/cracking_unit'/f'{key}.json').read_text())
            self.assertEqual(model['textures']['all'],'buildcraftpetroleum:block/cracking_unit')
            self.assertEqual(model['elements'],self.parts[part])
            for box in self.collision[part]:
                self.assertTrue(all(0<=a<b<=16 for a,b in zip(box[:3],box[3:])))
                for a,b,c in voxels(box[:3],box[3:]):
                    world=(a+x*16,b+y*16,c+z*16)
                    self.assertNotIn(world,collision);collision.add(world)
            for turn,d in enumerate(DIRECTIONS):
                for lit in ('false','true'):
                    item=variants[f'facing={d},lit={lit},part={part}']
                    self.assertEqual(item['model'],p['model']+('_active' if part==25 and lit=='true' else ''))
                    self.assertEqual(item.get('y',0),90*turn)
        self.assertEqual(collision,self.occupied)
        for part in range(144,168):
            for d in DIRECTIONS:
                for lit in ('false','true'):
                    self.assertEqual(variants[f'facing={d},lit={lit},part={part}']['model'],'buildcraftpetroleum:block/cracking_unit/empty')

    def test_visible_pipe_paths(self):
        for prefixes in [
            ['Primary bottom nozzle','Primary drain','Primary pipe to pump','Primary pump','Primary outlet elbow','Primary outlet line','Primary deck outlet'],
            ['Secondary takeoff','Secondary downcomer','Secondary deck flange','Secondary union','Secondary valve'],
            ['Feed riser','Feed vertical','Feed lower','Feed horizontal','Feed heater','Feed pipe union']]:
            self.assertTrue(connected(p for p,n in self.owners.items() if n.startswith(tuple(prefixes))),prefixes)

    def test_rotated_parts_and_ports(self):
        ports=LAYOUT['ports']
        self.assertEqual([(p['kind'],p['side']) for p in ports],
            [('fluid_input','north'),('fluid_output','east'),('mj_input','west'),('secondary_fluid_output','south')])
        self.assertEqual([x+6*z+24*y for x,y,z in (p['part_xyz'] for p in ports)],[3,11,6,21])
        java=(SHARED/'MachineLayout.java').read_text()
        self.assertIn('CRACKER(6,4,6,6,3,25)',java)
        self.assertIn('case 3 -> Direction.NORTH; case 11 -> Direction.EAST; case 21 -> Direction.SOUTH;',java)
        self.assertIn('this==CRACKER ? Direction.WEST : Direction.NORTH',java)
        delta={'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}
        for p in ports:
            x,y,z=p['center_xyz_model_pixels'];side=p['side']
            self.assertEqual(y,8)
            # Physical 10x10 flange, 6x6 open cavity, recessed bore at depth 3.
            def pos(t,h,k):
                return (x+t,h,k if side=='north' else 63-k) if side in ('north','south') else (k if side=='west' else 95-k,h,z+t)
            for t in range(-5,5):
                for h in range(3,13):
                    self.assertEqual(pos(t,h,0) in self.occupied,not(-3<=t<3 and 5<=h<11))
            self.assertTrue(all(pos(t,h,3) in self.occupied for t in range(-3,3) for h in range(5,11)))
        for t in range(4):
            w,d=(6,4) if t%2==0 else (4,6)
            cells={(*rotate_cell(x,z,t),y) for y in range(6) for z in range(4) for x in range(6)}
            self.assertEqual(cells,{(x,z,y) for y in range(6) for z in range(d) for x in range(w)})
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

    def test_preview_exactly_matches_assembled_faces(self):
        raw=(ASSETS/'preview/cracking_unit.mesh').read_bytes()
        self.assertEqual(raw,self.mesh)
        vertices=list(struct.iter_unpack('>5f',raw));cursor=0
        face_axis={'north':(2,False),'south':(2,True),'west':(0,False),'east':(0,True),'up':(1,True),'down':(1,False)}
        for i in range(144):
            offset=(i%6,i//24,i//6%4)
            elements=json.loads((ASSETS/f'models/block/cracking_unit/part_{i:03}.json').read_text())['elements']
            for e in elements:
                for side in e['faces']:
                    axis,positive=face_axis[side]
                    expected={tuple(e['to' if b else 'from'][k]/16+offset[k] for k,b in enumerate(bits)) for bits in product((False,True),repeat=3) if bits[axis]==positive}
                    self.assertEqual({tuple(v[:3]) for v in vertices[cursor:cursor+4]},expected,(i,e['name'],side))
                    cursor+=4
        self.assertEqual(cursor,len(vertices))

    def test_preview_and_menu_integration(self):
        mesh=(ASSETS/'preview/cracking_unit.mesh').read_bytes()
        self.assertEqual(len(mesh)%80,0);self.assertGreater(len(mesh),80*600)
        for quad in struct.iter_unpack('>20f',mesh):
            for i in range(0,20,5):
                x,y,z,u,v=quad[i:i+5];self.assertTrue(all(map(math.isfinite,(x,y,z,u,v))))
                self.assertTrue(0<=x<=6 and 0<=y<=6 and 0<=z<=4 and 0<=u<=1 and 0<=v<=1)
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
        self.assertIn('MachineLayout.VACUUM.count',block)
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
