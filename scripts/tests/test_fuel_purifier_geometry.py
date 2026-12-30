"""Approved fuel purifier geometry, part/export/preview parity and port rotation."""
import base64,json,struct,sys,unittest,re
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from export_polymerization_unit import export
from export_fuel_purifier import SIZE
from recolor_machine_ports import decode_png
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
SHARED=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
FACES=('north','east','south','west')
class FuelPurifierGeometryTest(unittest.TestCase):
 def test_exported_surface_and_collision(self):
  model=json.loads((ROOT/'scripts/data/fuel_purifier.bbmodel').read_text())
  parts,collision,mesh,solid,exposed=export(model,SIZE)
  self.assertEqual(len(parts),45)
  self.assertEqual((len(solid),len(exposed),sum(map(len,parts)),sum(map(len,collision))),(33977,20096,1504,340))
  self.assertEqual(mesh,(ASSETS/'preview/fuel_purifier.mesh').read_bytes())
  shape= (SHARED/'FuelPurifierShapes.java').read_text()
  arrays=re.findall(r'\{([^{}]*)\},\s*// (\d+)',shape)
  self.assertEqual(len(arrays),45)
  for raw,idx in arrays:
   i=int(idx);self.assertEqual([int(n) for n in re.findall(r'\d+',raw)],[v for box in collision[i] for v in box])
   self.assertEqual(json.loads((ASSETS/f'models/block/fuel_purifier/part_{i:03}.json').read_text())['elements'],parts[i])
  states=json.loads((ASSETS/'blockstates/fuel_purifier_part.json').read_text())['variants']
  self.assertEqual(len(states),1344)
  for p in range(168):
   for rot,f in enumerate(FACES):
    for lit in ('false','true'):
     state=states[f'facing={f},lit={lit},part={p}']
     target='empty' if p>=45 else f'part_{p:03}'+('_active' if p==17 and lit=='true' else '')
     self.assertEqual(state['model'],'buildcraftpetroleum:block/fuel_purifier/'+target)
     self.assertEqual(state.get('y',0),rot*90)
  # Texture preserved in all areas except the single, intentional idle LCD panel.
  size,rows,_=decode_png(base64.b64decode(model['textures'][0]['source'].split(',')[1]),allow_rgb=True)
  lcd=next(e for e in model['elements'] if e['name'].startswith('LCD display'));x,y,X,Y=lcd['faces']['north']['uv']
  actual_size,actual,_=decode_png((ASSETS/'textures/block/fuel_purifier.png').read_bytes(),allow_rgb=True)
  self.assertEqual(size,actual_size);channels=len(rows[0])//size[0]
  for yy in range(size[1]):
   expected=bytearray(rows[yy])
   if y<=yy<Y:
    for xx in range(x,X):
     for k in range(3):expected[channels*xx+k]//=4
   self.assertEqual(expected,actual[yy])
  # The exterior service connectors physically expose a 10x10 flange with a recessed 6x6 bore.
  for part,side,axis,coord,tc in [(5,'west',0,0,2),(9,'east',0,16,2),(12,'south',2,16,0)]:
   rim=[e for e in parts[part] if 'rim' in e['name'] and side in e['faces']]
   mask=set()
   for e in rim:
    self.assertEqual(e['from' if coord==0 else 'to'][axis],coord)
    mask.update((yy,tt) for yy in range(e['from'][1],e['to'][1]) for tt in range(e['from'][tc],e['to'][tc]))
   self.assertEqual(mask,{(y,t) for y in range(3,13) for t in range(3,13) if not(5<=y<11 and 5<=t<11)})
   bore=[e for e in parts[part] if ('recessed' in e['name']) and side in e['faces']]
   self.assertEqual(len(bore),1)
   self.assertEqual(bore[0]['from' if coord==0 else 'to'][axis],1 if coord==0 else 15)
  for rot in range(4):
   w,d=(5,3) if rot%2==0 else (3,5)
   def rotate(x,z):return [(x,z),(2-z,x),(4-x,2-z),(z,4-x)][rot]
   self.assertEqual({rotate(x,z) for x in range(5) for z in range(3)},{(x,z) for x in range(w) for z in range(d)})
   for x,z,face in [(0,1,'west'),(4,1,'east'),(2,2,'south')]:
    rx,rz=rotate(x,z);s=FACES[(FACES.index(face)+rot)%4];dx,dz={'north':(0,-1),'east':(1,0),'south':(0,1),'west':(-1,0)}[s]
    self.assertFalse(0<=rx+dx<w and 0<=rz+dz<d)
 def test_gauges_mount_on_tanks(self):
  model=json.loads((ROOT/'scripts/data/fuel_purifier.bbmodel').read_text())
  parts,_,_,_,_=export(model,SIZE)
  self.assertFalse(any(e['name'].startswith('Gauge nipple') for e in model['elements']))
  for x in (21,53):
   case=next(e for e in model['elements'] if e['name'].startswith('Gauge case') and e['from'][0]==x)
   face=next(e for e in model['elements'] if e['name'].startswith('Gauge face') and e['from'][0]==x+1)
   self.assertEqual((case['from'],case['to']),([x,29,16],[x+6,35,19]))
   self.assertEqual((face['from'],face['to']),([x+1,30,15],[x+5,34,16]))
   # Every pixel of the case's rear meets the tank body, flange or lid.
   tank=[e for e in model['elements'] if e['name'].startswith(('Filter housing','Upper flange','Removable lid'))]
   for xx in range(x,x+6):
    for yy in range(29,35):
     self.assertTrue(any(e['from'][0]<=xx<e['to'][0] and e['from'][1]<=yy<e['to'][1] and e['from'][2]<=19<e['to'][2] for e in tank))
   # The actual exported model exposes all 16 gauge pixels on the north side.
   pixels=set()
   for idx,part in enumerate(parts):
    dx,dy,dz=(idx%5*16,idx//15*16,idx//5%3*16)
    for e in part:
     if e['name']==face['name'] and 'north' in e['faces']:
      self.assertEqual(e['from'][2]+dz,15)
      pixels.update((xx+dx,yy+dy) for xx in range(e['from'][0],e['to'][0]) for yy in range(e['from'][1],e['to'][1]))
   self.assertEqual(pixels,{(xx,yy) for xx in range(x+1,x+5) for yy in range(30,34)})
 def test_profile_renderers(self):
  for target,row in registry().items():
   def read(name):
    pth='src/main/java/buildcraft/petroleum/'+name+'.java'
    return next(p/pth for p in reversed(layers(target,row)) if (p/pth).exists()).read_text()
   self.assertIn('PURIFIER(5,3,3,12,5,17)',read('MachineLayout'))
   self.assertIn('FuelPurifierShapes.shape',read('AtmosphericDistillerBlock'))
   self.assertIn('case PURIFIER -> PURIFIER_VERTICES',read('DistillerPreviewMesh'))
   name='DistillerPreviewRenderer' if row['source.family']=='old' or row['deps.minecraft']=='1.21.1' else 'DistillerGhostModern'
   self.assertIn('PURIFIER',read(name))
if __name__=='__main__':unittest.main()
