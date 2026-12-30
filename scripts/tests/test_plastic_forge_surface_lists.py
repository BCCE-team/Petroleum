"""Regression: Forge must never cull or relight an already-filtered shell as an opaque outward face."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest


class ForgeSurfaceLists(unittest.TestCase):
    def test_model_data_lists(self):
        source = (Path(__file__).resolve().parents[2] / 'source-platforms/forge/src/main/java/buildcraft/petroleum/ForgePlasticSurface.java').read_text()
        model = source.split('    private static final class SurfaceModel ', 1)[1].split('    private static final class QuadBank ', 1)[0]
        code = '''
import java.util.*;
class Probe {
 enum Direction {DOWN,UP,NORTH,SOUTH,WEST,EAST}
 static final class ModelProperty<T>{}
 static final ModelProperty<FaceLists> SURFACE=new ModelProperty<>();
 static final class BakedQuad {final int id; BakedQuad(int id){this.id=id;}}
 static final BakedQuad FALLBACK=new BakedQuad(-1);
 static class BakedModel{}
 static class BlockAndTintGetter{}
 static class BlockPos{}
 static class BlockState{}
 static class RandomSource{}
 static class RenderType{}
 static class ModelData {
  final Map<Object,Object> map=new HashMap<>();
  @SuppressWarnings("unchecked") <T> T get(ModelProperty<T> key){return (T)map.get(key);}
  ModelData derive(){ModelData d=new ModelData();d.map.putAll(map);return d;}
  <T> ModelData with(ModelProperty<T> key,T v){map.put(key,v);return this;}
  ModelData build(){return this;}
 }
 static class BakedModelWrapper<T> {
  BakedModelWrapper(T m){}
  public boolean useAmbientOcclusion(){return true;}
  public boolean useAmbientOcclusion(BlockState s){return true;}
  public boolean useAmbientOcclusion(BlockState s,RenderType r){return true;}
  public ModelData getModelData(BlockAndTintGetter l,BlockPos p,BlockState s,ModelData d){return d;}
  public List<BakedQuad> getQuads(BlockState s,Direction side,RandomSource r,ModelData d,RenderType layer){return List.of(FALLBACK);}
 }
 static class PlasticRenderSettings {static boolean enabled=false; static boolean doubleSided(){return enabled;}}
 static class QuadBank {
  BakedQuad get(Direction d,int c,int f){return new BakedQuad(1000*d.ordinal()+c*32+f*2);}
  BakedQuad getReverse(Direction d,int c,int f){return new BakedQuad(1000*d.ordinal()+c*32+f*2+1);}
 }
 interface Sink {void emit(Direction d,int cell,int frame,Direction cull);}
 static class PlasticSurface {
  static void emit(BlockAndTintGetter l,BlockPos p,BlockState s,Sink sink){
   sink.emit(Direction.DOWN,0,3,Direction.DOWN);
   sink.emit(Direction.EAST,1,2,Direction.EAST);
   sink.emit(Direction.UP,2,1,null);
  }
 }
 private static final class SurfaceModel @MODEL@
 static void ok(boolean condition){if(!condition)throw new AssertionError();}
 public static void main(String[] args){
  var model=new SurfaceModel(new BakedModel(),new QuadBank());
  var state=new BlockState();var random=new RandomSource();var layer=new RenderType();
  var base=new ModelData();var key=new ModelProperty<Integer>();base.with(key,42);
  var normal=model.getModelData(new BlockAndTintGetter(),new BlockPos(),state,base);
  ok(model.useAmbientOcclusion()&&model.useAmbientOcclusion(state)&&model.useAmbientOcclusion(state,layer));
  ok(model.getQuads(state,Direction.DOWN,random,normal,layer).size()==1);
  ok(model.getQuads(state,Direction.EAST,random,normal,layer).size()==1);
  ok(model.getQuads(state,null,random,normal,layer).size()==1);
  ok(model.getQuads(state,Direction.UP,random,normal,layer).isEmpty());
  ok(model.getQuads(state,Direction.DOWN,random,normal,layer).get(0).id==6);
  ok(model.getQuads(state,Direction.EAST,random,normal,layer).get(0).id==5036);
  ok(model.getQuads(state,null,random,normal,layer).get(0).id==1066);
  PlasticRenderSettings.enabled=true;
  var data=model.getModelData(new BlockAndTintGetter(),new BlockPos(),state,base);
  ok(data.get(key)==42);ok(base.get(SURFACE)==null);
  ok(!model.useAmbientOcclusion()&&!model.useAmbientOcclusion(state)&&!model.useAmbientOcclusion(state,layer));
  for(Direction d:Direction.values())ok(model.getQuads(state,d,random,data,layer).isEmpty());
  var general=model.getQuads(state,null,random,data,layer);
  ok(general.size()==6);
  int[] order={6,7,5036,5037,1066,1067};
  for(int i=0;i<order.length;i++)ok(general.get(i).id==order[i]);
  ok(model.getQuads(state,Direction.DOWN,random,base,layer).get(0)==FALLBACK);
  ok(model.getQuads(state,null,random,base,layer).get(0)==FALLBACK);
  System.out.println("FORGE_SURFACE_LISTS_PASS");
 }
}
'''.replace('@MODEL@', model)
        ecj = os.getenv('BCP_TEST_ECJ')
        compiler = ['java', '-jar', ecj, '-17', '-proc:none'] if ecj else ['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main']
        with tempfile.TemporaryDirectory() as tmp:
            src = Path(tmp) / 'Probe.java'
            src.write_text(code)
            subprocess.run(compiler + ['-d', tmp, str(src)], check=True)
            subprocess.run(['java', '-cp', tmp, 'Probe'], check=True)


if __name__ == '__main__':
    unittest.main()
