package buildcraft.petroleum;

/** Pure animation data, exported from the five-second Blockbench cycle (20 ticks/sec).
 * Each moving group has a translation in block units. The produced item is not baked
 * into the machine mesh: its scale is limited by the actual clearance above the die.
 */
final class PlasticPressAnimation {
    static final int CYCLE_TICKS=100;
    private static final float PIXEL=1f/16f;
    static final float MOLD_X=40*PIXEL, MOLD_Z=28*PIXEL, MOLD_FLOOR=14*PIXEL;
    private static final float[] HEAD_TIMES={0,10,24,43,54,100};
    private static final float[] HEAD_PIXELS={0,0,-9,-9,0,0};
    private static final float[] SHUTTLE_TIMES={0,54,67,79,93,100};
    private static final float[] SHUTTLE_PIXELS={0,0,20,20,0,0};
    private PlasticPressAnimation() {}

    record Sample(float headY,float shuttleX,float itemScale) {
        float itemX(){return MOLD_X+shuttleX;}
        float itemY(){return MOLD_FLOOR+itemScale*.5f;}
        float itemZ(){return MOLD_Z;}
    }
    static Sample sample(float tick) {
        if (!Float.isFinite(tick)) tick=0;
        tick=Math.max(0,Math.min(CYCLE_TICKS,tick));
        float head=piecewise(tick,HEAD_TIMES,HEAD_PIXELS)*PIXEL;
        float shuttle=piecewise(tick,SHUTTLE_TIMES,SHUTTLE_PIXELS)*PIXEL;
        // The nozzle is at y=23px at rest; the mold floor is at 14px.
        // As the nozzle retracts, grow the actual output into the available cavity.
        // The output disappears inside the discharge housing before the slide returns.
        float scale=tick>43 && tick<79
                ? Math.max(0,Math.min(8*PIXEL,9*PIXEL+head-PIXEL*.5f)):0;
        return new Sample(head,shuttle,scale);
    }

    private static float piecewise(float t,float[] times,float[] values) {
        for(int i=1;i<times.length;i++){
            if(t<=times[i]){
                float fraction=(t-times[i-1])/(times[i]-times[i-1]);
                return values[i-1]+fraction*(values[i]-values[i-1]);
            }
        }
        return values[values.length-1];
    }
}
