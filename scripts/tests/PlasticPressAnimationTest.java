package buildcraft.petroleum;

import java.util.Locale;

/** Reference poses sampled from the original five-second Blockbench timeline. */
public final class PlasticPressAnimationTest {
    private static int checks;
    private static void check(boolean ok,String label){
        if(!ok)throw new AssertionError(label);
        checks++;
    }
    private static void near(float a,float b,String label){check(Math.abs(a-b)<0.00001f,label+": "+a+" != "+b);}
    private static void pose(float t,float head,float shuttle){
        var s=PlasticPressAnimation.sample(t);
        near(s.headY(),head/16f,"head at "+t);
        near(s.shuttleX(),shuttle/16f,"shuttle at "+t);
    }
    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        pose(0,0,0);pose(10,0,0);pose(17,-4.5f,0);pose(24,-9,0);pose(43,-9,0);
        pose(48.5f,-4.5f,0);pose(54,0,0);pose(60.5f,0,10);
        pose(67,0,20);pose(79,0,20);pose(86,0,10);pose(93,0,0);pose(100,0,0);
        pose(-100,0,0);pose(1000,0,0);pose(Float.NaN,0,0);
        for(int i=0;i<=2000;i++){
            float tick=i/20f;
            var s=PlasticPressAnimation.sample(tick);
            check(s.headY()>=-.5625f&&s.headY()<=0,"mechanical head range");
            check(s.shuttleX()>=0&&s.shuttleX()<=1.25f,"mechanical shuttle range");
            check(s.itemScale()>=0&&s.itemScale()<=.5f,"item size fits mold");
            check(s.itemScale()==0||s.itemY()+s.itemScale()*.5f<=23/16f+s.headY(),"item never enters tool head");
            check(s.itemScale()==0||(tick>43&&tick<79),"item only during production/discharge");
            near(s.itemX(),40/16f+s.shuttleX(),"item follows shuttle");
            near(s.itemY()-s.itemScale()/2,14/16f,"item bottom follows mold floor");
            near(s.itemZ(),28/16f,"item centered in mold");
        }
        check(PlasticPressAnimation.sample(52.5f).itemScale()>0,"item forms as ram lifts");
        near(PlasticPressAnimation.sample(67).itemScale(),.5f,"full-sized molded product");
        check(PlasticPressAnimation.sample(79).itemScale()==0,"disappears into discharge");
        System.out.println("PASS press animation: "+checks+" checks");
    }
}
