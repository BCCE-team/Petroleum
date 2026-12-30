"""Both active displays select only new face textures and retain the original geometry."""
import json,re,struct,sys,unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from update_machine_terminals import LAYOUT

ASSETS='src/main/resources/assets/buildcraftpetroleum'
JAVA='src/main/java/buildcraft/petroleum'
class MachineTerminalsTest(unittest.TestCase):
    def test_asset_variants_and_face_continuity(self):
        for target,row in registry().items():
            for kind,(name,parts) in LAYOUT.items():
                with self.subTest(target=target,kind=kind):
                    def asset(path):
                        return next(p/ASSETS/path for p in reversed(layers(target,row)) if (p/ASSETS/path).is_file())
                    states=json.loads(asset(f'blockstates/{kind}_part.json').read_text())['variants']
                    texture=asset(f'textures/block/{kind}_display_active.png').read_bytes()
                    self.assertEqual(struct.unpack('>II',texture[16:24]),(16,16))
                    faces=set()
                    for i in parts:
                        models=f'models/block/{kind}/part_{i:03}'
                        idle=json.loads(asset(models+'.json').read_text())
                        active=json.loads(asset(models+'_active.json').read_text())
                        self.assertEqual({k:v for k,v in active['textures'].items() if k!='display_active'},idle['textures'])
                        self.assertEqual(active['textures']['display_active'],f'buildcraftpetroleum:block/{kind}_display_active')
                        self.assertEqual(len(idle['elements']),len(active['elements']))
                        changed=0
                        for before,after in zip(idle['elements'],active['elements']):
                            self.assertEqual({k:v for k,v in before.items() if k!='faces'},{k:v for k,v in after.items() if k!='faces'})
                            self.assertEqual(before['faces'].keys(),after['faces'].keys())
                            for side,f in before['faces'].items():
                                new=after['faces'][side]
                                if new==f:continue
                                changed+=1
                                self.assertEqual(side,'north')
                                self.assertTrue(before['name'].startswith(name))
                                self.assertEqual(new['texture'],'#display_active')
                                a,b,A,B=new['uv']
                                self.assertTrue(0<=a<A<=16 and 0<=b<B<=16)
                                for x in range(a,A):
                                    for y in range(b,B):
                                        self.assertNotIn((x,y),faces);faces.add((x,y))
                        self.assertEqual(changed,1)
                        for facing in ('north','east','south','west'):
                            b=states[f'facing={facing},lit=false,part={i}'];a=states[f'facing={facing},lit=true,part={i}']
                            self.assertEqual(a['model'],b['model']+'_active')
                            self.assertEqual(a.get('y'),b.get('y'))
                    width,height={'cracking_unit':(10,4),'polymerization_unit':(9,4),'plastic_press':(12,5),'fuel_purifier':(10,6),'vacuum_distiller':(9,4)}[kind]
                    self.assertEqual(faces,{(x,y) for x in range(width) for y in range(height)})
                    for key,state in states.items():
                        part=int(key.rsplit('=',1)[1])
                        self.assertEqual(state['model'].endswith('_active'),part in parts and 'lit=true' in key)

    def test_state_and_processing_in_every_profile(self):
        for target,row in registry().items():
            def read(name):
                return next(p/JAVA/(name+'.java') for p in reversed(layers(target,row)) if (p/JAVA/(name+'.java')).is_file()).read_text()
            b=read('AtmosphericDistillerBlock')
            self.assertIn('layout.isTerminalPart(state.getValue(PART)) && state.getValue(LIT) ? 8 : 0',b)
            self.assertIn('layout.isTerminalPart(before.getValue(PART))',b)
            self.assertIn('after.getValue(PART).equals(before.getValue(PART))',b)
            self.assertIn('kind.isTerminalPart(part)',read('DistillerConstruction'))
            for name in ('CrackingUnitProcessing','PolymerizationProcessing','VacuumDistillerProcessing'):
                s=read(name)
                self.assertIn('DistillerProcessing.terminal(level,origin,facing,layout,process(level,origin,facing,controller))',s)
                self.assertIn('controller.advanceProgress();return true;',s)
                self.assertIn('machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;',s)
if __name__=='__main__':unittest.main()
