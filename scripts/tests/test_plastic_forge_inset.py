"""Exercise the Forge quad-bank reverse routine (exact production method)."""
import os
from pathlib import Path
import subprocess
import tempfile
import unittest

class ForgeInsetTest(unittest.TestCase):
    def test_reverse_native_vertex_layout(self):
        root=Path(__file__).resolve().parents[2]
        production=(root/"source-platforms/forge/src/main/java/buildcraft/petroleum/ForgePlasticSurface.java").read_text()
        reverse="private static BakedQuad reverse("+production.split("private static BakedQuad reverse(",1)[1].split("private static int index(",1)[0]
        code="""
class Probe {
enum Direction {
 DOWN(0,-1,0), UP(0,1,0), NORTH(0,0,-1), SOUTH(0,0,1), WEST(-1,0,0), EAST(1,0,0);
 final int x,y,z; Direction(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
 int getStepX(){return x;} int getStepY(){return y;} int getStepZ(){return z;}
 Direction getOpposite(){return values()[ordinal()^1];}
}
static class TextureAtlasSprite {}
record BakedQuad(int[] vertices,int tint,Direction face,TextureAtlasSprite sprite,boolean shade){
 int[] getVertices(){return vertices;}
}
static class ForgeHooksClient {
 static void fillNormal(int[] vertices,Direction face){for(int v=0;v<4;v++)vertices[v*8+7]=face.ordinal();}
}
@REVERSE@
static void check(boolean b){if(!b)throw new AssertionError();}
public static void main(String[] args){
 int checks=0;
 for(Direction face:Direction.values())for(int cell=0;cell<8;cell++)for(int tile=0;tile<16;tile++){
  int[] input=new int[32];
  int a=face.x!=0?0:face.y!=0?1:2;
  float[] start={(cell&1)*.5F,((cell>>1)&1)*.5F,((cell>>2)&1)*.5F};
  for(int v=0;v<4;v++){
   int i=v*8;
   for(int k=0;k<3;k++)input[i+k]=Float.floatToRawIntBits(start[k]+(k==a?((face.x+face.y+face.z)>0?.5F:0F):((v>>(k%2))&1)*.5F));
   input[i+3]=0xffffffff;
   input[i+4]=Float.floatToRawIntBits((tile*4+v)/64F);
   input[i+5]=Float.floatToRawIntBits((tile*4+3-v)/64F);
   input[i+6]=0;input[i+7]=face.ordinal();
  }
  TextureAtlasSprite sprite=new TextureAtlasSprite();
  var out=reverse(new BakedQuad(input,-1,face,sprite,false),sprite,face);
  check(out.face==face.getOpposite()&&!out.shade&&out.sprite==sprite);
  for(int v=0;v<4;v++){
   int b=((4-v)&3)*8,o=v*8;
   for(int k=0;k<3;k++){
    float displacement=Float.intBitsToFloat(out.vertices[o+k])-Float.intBitsToFloat(input[b+k]);
    float expected=-(k==0?face.x:k==1?face.y:face.z)/1024F;
    check(displacement==expected);checks++;
   }
   for(int k=3;k<=6;k++){check(input[b+k]==out.vertices[o+k]);checks++;}
   check(out.vertices[o+7]==face.getOpposite().ordinal());checks++;
  }
 }
 System.out.println("FORGE_PLASTIC_INSET_PASS "+checks);
}
}
""".replace("@REVERSE@",reverse)
        ecj=os.getenv("BCP_TEST_ECJ")
        compiler=["java","-jar",ecj,"-17","-proc:none"] if ecj else ["java","-m","jdk.compiler/com.sun.tools.javac.Main"]
        with tempfile.TemporaryDirectory() as tmp:
            src=Path(tmp)/"Probe.java";src.write_text(code)
            subprocess.run(compiler+["-d",tmp,str(src)],check=True)
            subprocess.run(["java","-cp",tmp,"Probe"],check=True)
if __name__=="__main__":unittest.main()
