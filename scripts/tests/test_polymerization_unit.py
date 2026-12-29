"""Regression checks for the 5x3x4 polymerizer's exported geometry and sided endpoints."""
import json,re,struct,math,sys,unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from export_polymerization_unit import export
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHARED=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
DIRECTIONS=('north','east','south','west')
FACES={'west':(0,-1),'east':(0,1),'down':(1,-1),'up':(1,1),'north':(2,-1),'south':(2,1)}
class PolymerizationUnitTest(unittest.TestCase):
 def test_mesh_and_collision(self):
  raw=(SHARED/'PolymerizationUnitShapes.java').read_text()
  data=re.findall(r'\{([^{}]*)\},\s*// (\d+)',raw)
  self.assertEqual(len(data),60)
  variants=json.loads((ASSETS/'blockstates/polymerization_unit_part.json').read_text())['variants']
  self.assertEqual(len(variants),144*4*2)
  solids=set(); faces=set(); quads=0; ordered_faces=[]
  for nums,idx in data:
   i=int(idx);offset=(i%5*16,i//15*16,i//5%3*16)
   values=[int(n) for n in re.findall(r'\d+',nums)]
   self.assertEqual(len(values)%6,0)
   for a,b,c,A,B,C in zip(*[iter(values)]*6):
    self.assertTrue(0<=a<A<=16 and 0<=b<B<=16 and 0<=c<C<=16)
    solids.update((x+offset[0],y+offset[1],z+offset[2]) for x in range(a,A) for y in range(b,B) for z in range(c,C))
   model=json.loads((ASSETS/'models/block/polymerization_unit'/f'part_{i:03}.json').read_text())
   self.assertEqual(model['textures']['all'],'buildcraftpetroleum:block/polymerization_unit')
   for e in model['elements']:
    self.assertTrue(all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])))
    for f,uv in e['faces'].items():
     axis,sign=FACES[f]; a,b=[j for j in range(3) if j!=axis]
     low=[x+y for x,y in zip(e['from'],offset)];high=[x+y for x,y in zip(e['to'],offset)]
     self.assertEqual(uv['texture'],'#all')
     u,v,U,V=uv['uv'];self.assertTrue(0<=u<U<=16 and 0<=v<V<=16)
     for x in range(low[a],high[a]):
      for y in range(low[b],high[b]):
       key=(f,(high if sign>0 else low)[axis],x,y)
       self.assertNotIn(key,faces)
       faces.add(key)
     ordered_faces.append((f,low,high,uv['uv']))
     quads+=1
   for turn,d in enumerate(DIRECTIONS):
    for lit in ('false','true'):
     var=variants[f'facing={d},lit={lit},part={i}']
     self.assertEqual(var['model'],f'buildcraftpetroleum:block/polymerization_unit/part_{i:03}'+('_active' if i in (18,19) and lit=='true' else ''))
     self.assertEqual(var.get('y',0),turn*90)
  exposed=set()
  for p in solids:
   for f,(axis,sign) in FACES.items():
    n=list(p);n[axis]+=sign
    if tuple(n) not in solids:
     a,b=[i for i in range(3) if i!=axis]
     exposed.add((f,p[axis]+(sign>0),p[a],p[b]))
  self.assertEqual(faces,exposed)
  self.assertEqual(quads,1225)
  mesh=(ASSETS/'preview/polymerization_unit.mesh').read_bytes()
  self.assertEqual(len(mesh),quads*80)
  for quad,(face,low,high,uv) in zip(struct.iter_unpack('>20f',mesh),ordered_faces):
   for j in range(0,20,5):
    x,y,z,u,v=quad[j:j+5]
    self.assertTrue(all(map(math.isfinite,(x,y,z,u,v))) and 0<=x<=5 and 0<=y<=4 and 0<=z<=3 and 0<=u<=1 and 0<=v<=1)
   a,b,c=(quad[i:i+3] for i in (0,5,10))
   ab=[b[i]-a[i] for i in range(3)];ac=[c[i]-a[i] for i in range(3)]
   normal=[ab[(i+1)%3]*ac[(i+2)%3]-ab[(i+2)%3]*ac[(i+1)%3] for i in range(3)]
   axis,sign=FACES[face]
   self.assertGreater(normal[axis]*sign,0)
   self.assertEqual(len({tuple(quad[i:i+3]) for i in range(0,20,5)}),4)
   self.assertEqual({tuple(quad[i+3:i+5]) for i in range(0,20,5)},
                    {(u/16,v/16) for u in (uv[0],uv[2]) for v in (uv[1],uv[3])})
   for j in range(0,20,5):
    pos=quad[j:j+3]
    for k in range(3):
     self.assertIn(pos[k],(low[k]/16,high[k]/16))
    self.assertEqual(pos[axis],(high if sign>0 else low)[axis]/16)
  for i in range(60,144):
   for d in DIRECTIONS:
    for lit in ('false','true'):
     self.assertTrue(variants[f'facing={d},lit={lit},part={i}']['model'].endswith('/empty'))
 def test_ports_rotation(self):
  layout=(SHARED/'MachineLayout.java').read_text()
  self.assertIn('POLYMERIZER(5,3,4,12,5,18,19)',layout)
  self.assertIn('part==9 ? Direction.EAST',layout)
  self.assertIn('part==inputPart ? Direction.WEST : part==9 ? Direction.EAST',layout)
  self.assertIn('this==POLYMERIZER || this==PURIFIER ? Direction.SOUTH',layout)
  for turns in range(4):
   w,d=(5,3) if turns%2==0 else (3,5)
   def rotate(x,z): return [(x,z),(2-z,x),(4-x,2-z),(z,4-x)][turns]
   self.assertEqual({rotate(x,z) for x in range(5) for z in range(3)},{(x,z) for x in range(w) for z in range(d)})
   for x,z,direction in [(0,1,'west'),(4,1,'east'),(2,2,'south')]:
    rx,rz=rotate(x,z);s=DIRECTIONS[(DIRECTIONS.index(direction)+turns)%4]
    dx,dz={'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}[s]
    self.assertFalse(0<=rx+dx<w and 0<=rz+dz<d)
  for i,axis,coord,prefix in [(5,0,0,'Feed flange rim'),(9,0,16,'Product flange rim'),(12,2,16,'MJ brass rim')]:
   model=json.loads((ASSETS/'models/block/polymerization_unit'/f'part_{i:03}.json').read_text())
   rim=[e for e in model['elements'] if e['name'].startswith(prefix) and e['from' if coord==0 else 'to'][axis]==coord]
   self.assertTrue(rim)
   for j in [n for n in range(3) if n!=axis]:
    self.assertEqual(min(e['from'][j] for e in rim)+max(e['to'][j] for e in rim),16)
 def test_export_overlap_uv_and_cell_edges(self):
  # Two overlapping cubes straddle x=16. Neither their overlap plane nor
  # the 16-pixel cell split should emit a face. North crops right-to-left.
  def cube(name,lo,hi):
   return dict(name=name,type='cube',export=True,**{'from':lo,'to':hi},
       faces={face:{'texture':0,'uv':[0,0,16,16]} for face in FACES})
  model={'resolution':{'width':16,'height':16},'textures':[{}],
       'elements':[cube('A',[12,2,3],[20,6,7]),cube('B',[18,2,3],[24,6,7])]}
  parts,collision,mesh,solids,exposed=export(model)
  self.assertEqual(len(parts),60)
  self.assertEqual(len(solids),12*4*4)
  self.assertEqual(len(exposed),2*4*4+4*12*4)
  self.assertFalse(any(f in ('east','west') and plane in (16,18,20)
                       for f,plane,_,_ in exposed))
  clipped=[e['faces']['north']['uv'] for e in parts[0]
           if e['name']=='A' and 'north' in e['faces']]
  self.assertEqual(clipped,[[8.0,0.0,16.0,16.0]])
  self.assertEqual(sum((box[3]-box[0])*(box[4]-box[1])*(box[5]-box[2])
                       for part in collision for box in part),len(solids))
  self.assertEqual(len(mesh),80*sum(map(len,parts)))
  self.assertEqual(export(model),(parts,collision,mesh,solids,exposed))
 def test_effective_loaders(self):
  for target,row in registry().items():
   with self.subTest(target=target):
    def source(name):
     for layer in reversed(layers(target,row)):
      p=layer/'src/main/java/buildcraft/petroleum'/f'{name}.java'
      if p.is_file():return p.read_text()
     self.fail(f'{target} missing {name}')
    platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
    self.assertIn('polymerization_unit_part',source(platform+'Distiller'))
    self.assertIn('MachineLayout.POLYMERIZER',source(platform+'Distiller'))
    self.assertIn('polymerizer',source(platform+'DistillerPorts'))
    self.assertIn('isItemOutput',source(platform+'DistillerPorts'))
    self.assertIn('isFluidPort',source(platform+'DistillerPorts'))
    self.assertIn('PolymerProduct',source('DistillerStoragePersistence'))
    renderer='DistillerPreviewRenderer' if row['source.family']=='old' or row['deps.minecraft']=='1.21.1' else 'DistillerGhostModern'
    self.assertIn('POLYMERIZER',source(renderer))
    self.assertIn('vertices(layout)',source(renderer))
if __name__=='__main__':unittest.main()
