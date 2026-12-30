"""Exact approved geometry and common loader registration for vacuum distiller."""
import base64,json,re,struct,sys,unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from export_polymerization_unit import export
from export_vacuum_distiller import SIZE
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
JAVA=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
FACES=('north','east','south','west')

class VacuumDistillerTest(unittest.TestCase):
 def test_exact_geometry(self):
  model=json.loads((ROOT/'scripts/data/vacuum_distiller.bbmodel').read_text())
  parts,collision,mesh,solid,exposed=export(model,SIZE)
  self.assertEqual(len(parts),168)
  self.assertEqual((len(solid),len(exposed),sum(map(len,parts)),sum(map(len,collision))),(126232,49336,2975,1065))
  self.assertEqual(mesh,(ASSETS/'preview/vacuum_distiller.mesh').read_bytes())
  self.assertEqual(base64.b64decode(model['textures'][0]['source'].split(',')[1]),(ASSETS/'textures/block/vacuum_distiller.png').read_bytes())
  arrays=re.findall(r'\{([^{}]*)\},\s*// (\d+)',(JAVA/'VacuumDistillerShapes.java').read_text())
  self.assertEqual(len(arrays),168)
  for raw,idx in arrays:
   i=int(idx)
   self.assertEqual([int(n) for n in re.findall(r'\d+',raw)],[v for b in collision[i] for v in b])
   self.assertEqual(json.loads((ASSETS/f'models/block/vacuum_distiller/part_{i:03}.json').read_text())['elements'],parts[i])
  for part,face,axis,boundary in ((6,'west',0,0),(11,'east',0,16),(23,'east',0,16),(21,'south',2,16)):
   self.assertTrue(any(face in e['faces'] and e['from' if boundary==0 else 'to'][axis]==boundary for e in parts[part]),(part,face))
 def test_construction_preview_matches_assembled_parts(self):
  # Compare actual mesh positions with independent 6-wide / 4-deep part indexing.
  # The old exporter used the polymerizer's 5-wide / 3-deep indexing here.
  vertices=list(struct.iter_unpack('>5f',(ASSETS/'preview/vacuum_distiller.mesh').read_bytes()))
  cursor=0
  face_axis={'north':(2,False),'south':(2,True),'west':(0,False),'east':(0,True),'up':(1,True),'down':(1,False)}
  for i in range(168):
   offset=(i%6, i//24, (i//6)%4)
   elements=json.loads((ASSETS/f'models/block/vacuum_distiller/part_{i:03}.json').read_text())['elements']
   for e in elements:
    for side,face in e['faces'].items():
     axis,positive=face_axis[side]
     from itertools import product
     expected={tuple((e['to' if b else 'from'][k]/16+offset[k]) for k,b in enumerate(bits))
               for bits in product((False,True),repeat=3) if bits[axis]==positive}
     actual={tuple(v[:3]) for v in vertices[cursor:cursor+4]}
     self.assertEqual(actual,expected,(i,e['name'],side))
     for x,y,z,u,v in vertices[cursor:cursor+4]:
      self.assertTrue(0<=x<=6 and 0<=y<=7 and 0<=z<=4)
      self.assertTrue(0<=u<=1 and 0<=v<=1)
      # Every facing stays within the rotated construction footprint.
      for rx,rz,w,d in ((x,z,6,4),(4-z,x,4,6),(6-x,4-z,6,4),(z,6-x,4,6)):
       self.assertTrue(0<=rx<=w and 0<=rz<=d)
     cursor+=4
  self.assertEqual(cursor,len(vertices))
 def test_all_states(self):
  for name in ('vacuum_distiller','atmospheric_distiller','cracking_unit','polymerization_unit','plastic_press','fuel_purifier'):
   s=json.loads((ASSETS/f'blockstates/{name}_part.json').read_text())['variants']
   self.assertEqual(len(s),168*8)
   for i in range(168):
    for rot,d in enumerate(FACES):
     for lit in ('true','false'):
      state=s[f'facing={d},lit={lit},part={i}']
      if not state['model'].endswith('/empty'):self.assertEqual(state.get('y',0),rot*90)
      self.assertTrue((ASSETS/'models'/ (state['model'].split(':')[1]+'.json')).exists(),state)
      if name=='vacuum_distiller':self.assertEqual(state['model'],f'buildcraftpetroleum:block/vacuum_distiller/part_{i:03}'+('_active' if i in (27,28) and lit=='true' else ''))
 def test_profiles(self):
  for target,row in registry().items():
   with self.subTest(target=target):
    def read(name):
     p='src/main/java/buildcraft/petroleum/'+name+'.java'
     return next(l/p for l in reversed(layers(target,row)) if (l/p).exists()).read_text()
    prefix={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
    reg=read(prefix+'Distiller')
    self.assertIn('"vacuum_distiller_part"',reg)
    self.assertIn('MachineLayout.VACUUM',reg)
    self.assertIn('vacuum',read(prefix+'DistillerPorts'))
    self.assertIn('VacuumDistillerMenu',reg)
    self.assertIn('VacuumDistillerProcessing.tick',read('AtmosphericDistillerBlock'))
    self.assertIn('VacuumDistillerShapes.shape',read('AtmosphericDistillerBlock'))
    c=read('DistillerConstruction')
    self.assertIn('VacuumDistillerMenu.provider',read('DistillerMenu'))
    self.assertIn('if(hitKind==null||player.isShiftKeyDown())',c)
    self.assertLess(c.index('Search vacuum=search'),c.index('Search large=search'))
    self.assertIn('case VACUUM -> VACUUM_VERTICES',read('DistillerPreviewMesh'))
    name='DistillerPreviewRenderer' if row['source.family']=='old' or row['deps.minecraft']=='1.21.1' else 'DistillerGhostModern'
    self.assertIn('VACUUM',read(name))
if __name__=='__main__': unittest.main()
