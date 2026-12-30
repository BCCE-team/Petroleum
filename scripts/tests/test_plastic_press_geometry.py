"""Regression tests: native model assets, fractional geometry, ports and layout."""
import base64,json,math,re,struct,sys,unittest,subprocess,tempfile,shutil
from pathlib import Path
from itertools import product
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from materialize_sources import ROOT,registry,layers
from export_plastic_press import split,export,SIZE,PARTS,TERMINALS,offset_for,FACES
ASSETS=ROOT/'source-shared/src/main/resources/assets/buildcraftpetroleum'
JAVA=ROOT/'source-shared/src/main/java/buildcraft/petroleum'
MODEL=json.loads((ROOT/'scripts/data/plastic_press.bbmodel').read_text())
DIRECTIONS=('north','east','south','west')
PORTS={1:('north','ITEM IN 1'),3:('north','ITEM IN 2'),5:('west','LIQUID IN'),9:('east','ITEM OUT'),17:('south','MJ IN')}

def mesh_verify(mesh):
    assert len(mesh)%80==0 and mesh
    for quad in struct.iter_unpack('>20f',mesh):
        a,b,c,d=[quad[i:i+3] for i in (0,5,10,15)]
        for i in (0,5,10,15):
            x,y,z,u,v=quad[i:i+5]
            assert all(map(math.isfinite,(x,y,z,u,v)))
            assert 0<=x<=5 and 0<=y<=3 and 0<=z<=4 and 0<=u<=1 and 0<=v<=1
        e=[b[i]-a[i] for i in range(3)];f=[c[i]-a[i] for i in range(3)]
        n=[e[(i+1)%3]*f[(i+2)%3]-e[(i+2)%3]*f[(i+1)%3] for i in range(3)]
        assert sum(x!=0 for x in n)==1
        assert len({a,b,c,d})==4
        assert sum(n[i]*(d[i]-a[i]) for i in range(3))==0

class PressGeometryTest(unittest.TestCase):
    def test_exact_model_and_meshes(self):
        full,static,moving=split(MODEL)
        self.assertEqual(len(full),179)
        self.assertEqual(set(moving),{'head','ram','shuttle'})
        self.assertEqual(sum(map(len,moving.values())),12)
        _,collision,full_mesh,volume,_=export(full)
        self.assertAlmostEqual(volume,63296.85)
        self.assertEqual((ASSETS/'preview/plastic_press.mesh').read_bytes(),full_mesh)
        mesh_verify(full_mesh)
        parts,_,_,_,_=export(static)
        all_moving_names={e['name'] for group in moving.values() for e in group}
        for i,elements in enumerate(parts):
            actual=json.loads((ASSETS/f'models/block/plastic_press/part_{i:03}.json').read_text())
            self.assertEqual(actual,{'textures':{'all':'buildcraftpetroleum:block/plastic_press','particle':'buildcraftpetroleum:block/plastic_press'},'elements':elements})
            for e in elements:
                self.assertNotIn(e['name'],all_moving_names)
                self.assertTrue(all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])))
        for group,elems in moving.items():
            _,_,mesh,_,_=export(elems)
            self.assertEqual((ASSETS/f'preview/plastic_press_{group}.mesh').read_bytes(),mesh)
            mesh_verify(mesh)
        rows=re.findall(r'\{([^{}]*)\},\s*// (\d+)',(JAVA/'PlasticPressShapes.java').read_text())
        self.assertEqual(len(rows),60)
        for data,idx in rows:
            expected=[n for b in collision[int(idx)] for n in b]
            values=[float(v) for v in data.split(',') if v.strip()]
            self.assertEqual(values,expected)
        atlas=(ASSETS/'textures/block/plastic_press.png').read_bytes()
        self.assertEqual(base64.b64decode(MODEL['textures'][0]['source'].split(',',1)[1]),atlas)
        self.assertEqual(struct.unpack('>II',atlas[16:24]),(1024,1024))

    def test_mj_marker_removed_but_port_preserved(self):
        full,static,moving=split(MODEL)
        self.assertFalse(any(e['name']=='MJ power marker' for e in full))
        self.assertEqual(len([e for e in static if e['name'].startswith('MJ IN')]),9)
        self.assertEqual(next(e for e in static if e['name']=='MJ power box')['to'],[46,16,58])
        parts,_,_,_,_=export(static)
        self.assertFalse(any(e['name']=='MJ power marker' for part in parts for e in part))

    def test_operator_view_and_outlet_clearance(self):
        full,static,moving=split(MODEL)
        by_name={e['name']:e for e in full}
        screen=by_name['Terminal active LCD']
        self.assertEqual(screen['from'],[61,27,32.75])
        self.assertEqual(screen['to'],[73,32,33])
        # Every screen point has an unobstructed elevated approach from the
        # operator side of the press, including the lowest row above the hood.
        for x,y in product(range(61,73),range(27,32)):
            self.assertFalse(any(e is not screen and e['from'][0]<=x+.5<e['to'][0]
                                 and e['from'][2]<screen['from'][2]
                                 and max(e['from'][1],y+.5+max(0,screen['from'][2]-e['to'][2])*.5)
                                     <min(e['to'][1],y+.5+(screen['from'][2]-e['from'][2])*.5) for e in static))
        for roller in (e for e in full if e['name']=='Conveyor roller'):
            self.assertEqual(roller['to'][1],by_name['Sliding mold bed']['from'][1])
        def intersects(a,b,dx):
            return all(max(a['from'][i]+(dx if i==0 else 0), b['from'][i]) <
                       min(a['to'][i]+(dx if i==0 else 0), b['to'][i]) for i in range(3))
        # Sweep the entire original shuttle travel; the conveyor rollers lie
        # immediately underneath, not inside the moving mold.
        outlet={e['uuid'] for e in full if e['name'].startswith(('Outlet ','Conveyor roller','Discharge elbow','Terminal '))}
        for dx in range(21):
            for e in moving['shuttle']:
                self.assertFalse(any(b['uuid'] in outlet and intersects(e,b,dx) for b in static))
        self.assertEqual(by_name['Discharge elbow']['from'][0],by_name['Sliding mold bed']['to'][0]+20)

    def test_all_blockstates_and_ports(self):
        states=json.loads((ASSETS/'blockstates/plastic_press_part.json').read_text())['variants']
        self.assertEqual(len(states),1344)
        for i in range(168):
            for turn,d in enumerate(DIRECTIONS):
                for lit in ('false','true'):
                    state=states[f'facing={d},lit={lit},part={i}']
                    name=f'part_{i:03}' if i<60 else 'empty'
                    if i in TERMINALS and lit=='true':name+='_active'
                    self.assertEqual(state.get('y',0),turn*90)
                    self.assertEqual(state['model'],'buildcraftpetroleum:block/plastic_press/'+name)
        source=(JAVA/'PlasticPressShapes.java').read_text()
        rows={int(i):[float(v) for v in data.split(',') if v.strip()]
              for data,i in re.findall(r'\{([^{}]*)\},\s*// (\d+)',source)}
        for part,(side,label) in PORTS.items():
            model=json.loads((ASSETS/f'models/block/plastic_press/part_{part:03}.json').read_text())
            axis,sign,*_=FACES[side];plane=0 if sign<0 else 16
            mouth=[e for e in model['elements'] if side in e['faces'] and e['name'].startswith(label)
                   and e['from' if plane==0 else 'to'][axis]==plane]
            self.assertEqual(len(mouth),4,part)
            across=[k for k in range(3) if k!=axis]
            for k in across:
                self.assertEqual(min(e['from'][k] for e in mouth),3)
                self.assertEqual(max(e['to'][k] for e in mouth),13)
            for box in zip(*[iter(rows[part])]*6):
                if box[axis+(3 if sign>0 else 0)]!=plane:continue
                self.assertFalse(all(min(box[k+3],11)>max(box[k],5) for k in across),(part,box))
            # The exact 6x6 bore is visible from every facing and unoccluded.
            for x,y in product(range(5,11),repeat=2):
                count=sum(e['from'][across[0]]<=x+.5<e['to'][across[0]] and
                          e['from'][across[1]]<=y+.5<e['to'][across[1]] for e in mouth)
                self.assertEqual(count,0)

    def test_effective_source_profiles(self):
        for target,row in registry().items():
            with self.subTest(target=target):
                def source(name):
                    return next(p/'src/main/java/buildcraft/petroleum'/f'{name}.java' for p in reversed(layers(target,row))
                                if (p/'src/main/java/buildcraft/petroleum'/f'{name}.java').is_file()).read_text()
                platform={'fabric':'Fabric','forge':'Forge','neoforge':'Neo'}[row['source.platform']]
                self.assertIn('plastic_press_part',source(platform+'Distiller'))
                self.assertIn('MachineLayout.PRESS',source(platform+'Distiller'))
                self.assertIn('press',source(platform+'DistillerPorts'))
                self.assertIn('PlasticPressShapes.shape',source('AtmosphericDistillerBlock'))
                renderer='DistillerPreviewRenderer' if row['source.family']=='old' or row['deps.minecraft']=='1.21.1' else 'DistillerGhostModern'
                self.assertIn('MachineLayout.PRESS',source(renderer))
                self.assertIn('PRESS',source('MachineLayout'))
                self.assertIn('case PRESS -> press',source('DistillerConstruction'))

    def test_real_java_layout(self):
        # Runs the exact MachineLayout source against minimal coordinate/block-state fixtures;
        # no game APIs or renderer are emulated.
        java=shutil.which('java')
        if not java:self.skipTest('Java unavailable')
        javac=shutil.which('javac')
        compiler=[javac] if javac else [java,'-m','jdk.compiler/com.sun.tools.javac.Main']
        if subprocess.run(compiler+['-version'],capture_output=True).returncode:self.skipTest('Java compiler unavailable')
        with tempfile.TemporaryDirectory() as work:
            w=Path(work);f=Path(__file__).parent/'polymer_fixture'
            selected=['net/minecraft/core/BlockPos.java','net/minecraft/core/Direction.java',
                'net/minecraft/world/item/Item.java','net/minecraft/world/level/block/Block.java','net/minecraft/world/level/block/state/BlockState.java',
                'net/minecraft/world/level/Level.java','buildcraft/petroleum/AtmosphericDistillerBlock.java',
                'buildcraft/petroleum/DistillerConstruction.java']
            probe=w/'PlasticPressLayoutProbe.java'
            probe.write_text('''
package buildcraft.petroleum;
import java.util.*;
import net.minecraft.core.*;
final class PlasticPressLayoutProbe {
 static int n;
 static void check(boolean b){n++;if(!b)throw new AssertionError("case "+n);}
 public static void main(String[] args) {
  MachineLayout p=MachineLayout.PRESS; BlockPos o=new BlockPos(-90,64,200);
  check(p.count==60&&p.width==5&&p.height==3&&p.depth==4&&p.energyPart==17&&p.inputPart==5);
  for (Direction f:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}) {
    Set<BlockPos> coords=new HashSet<>();
    for(int i=0;i<60;i++){
      BlockPos q=p.offset(i,f);coords.add(q);
      check(p.contains(o,o.offset(q),f));
      check(p.originOf(o.offset(q),i,f).equals(o));
      check(p.rotateX(i%5+.5f,i/5%4+.5f,f)==q.getX()+.5f);
      check(p.rotateZ(i%5+.5f,i/5%4+.5f,f)==q.getZ()+.5f);
      check(p.validPart(i));
      check(p.isTerminalPart(i)==(i==33||i==34));
      check(p.itemInputSide(i)==((i==1||i==3)?Direction.NORTH:null));
      check(p.itemSide(i)==(i==9?Direction.EAST:null));
      check(p.fluidSide(i)==(i==5?Direction.WEST:null));
    }
    check(coords.size()==60);
    check(p.energySide()==Direction.SOUTH);
  }
  check(!p.validPart(-1)&&!p.validPart(60)&&!p.validPart(143));
  System.out.println("Plastic press layout checks: "+n);
 }
}''')
            subprocess.run(compiler+['-d',str(w),str(JAVA/'MachineLayout.java'),str(probe)]+[str(f/a) for a in selected],check=True)
            subprocess.run([java,'-cp',str(w),'buildcraft.petroleum.PlasticPressLayoutProbe'],check=True)

if __name__=='__main__':unittest.main()
