package buildcraft.petroleum;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable client-side snapshot. No world lookup is performed by deferred geometry submission. */
record PlasticPressRenderFrame(Direction facing,BlockPos controller,PlasticPressAnimation.Sample sample,ItemStack product) {
    private static final Map<AtmosphericDistillerPortEntity,Received> RECEIVED=new WeakHashMap<>();
    private record Received(int progress,long gameTick) {}

    static boolean controller(AtmosphericDistillerPortEntity port) {
        BlockState state=port.getBlockState();
        return MachineLayout.of(state)==MachineLayout.PRESS && state.getValue(AtmosphericDistillerBlock.PART)==MachineLayout.PRESS.energyPart;
    }

    static PlasticPressRenderFrame capture(AtmosphericDistillerPortEntity port,float partialTick) {
        if(port.isRemoved()||port.getLevel()==null||!controller(port)) return null;
        Direction facing=port.getBlockState().getValue(AtmosphericDistillerBlock.FACING);
        int progress=port.pressRenderProgress();
        float tick=progress;
        synchronized(RECEIVED){
            if(progress<=0) RECEIVED.remove(port);
            else{
                long now=port.getLevel().getGameTime();
                Received old=RECEIVED.get(port);
                if(old==null||old.progress()!=progress||now<old.gameTick()){
                    old=new Received(progress,now);
                    RECEIVED.put(port,old);
                }
                // The controller sends a sample every two server ticks and immediate
                // start/reset notifications. Never extrapolate beyond that sample interval.
                tick+=Math.max(0,Math.min(2f,(float)(now-old.gameTick())+Math.max(0,Math.min(1,partialTick))));
            }
        }
        var sample=PlasticPressAnimation.sample(tick);
        return new PlasticPressRenderFrame(facing,MachineLayout.PRESS.offset(MachineLayout.PRESS.energyPart,facing),
                sample,sample.itemScale()>0?port.pressRenderStack():ItemStack.EMPTY);
    }

    float localX(float x,float z){return MachineLayout.PRESS.rotateX(x,z,facing)-controller.getX();}
    float localZ(float x,float z){return MachineLayout.PRESS.rotateZ(x,z,facing)-controller.getZ();}
    float localY(float y){return y-controller.getY();}
    int rotationDegrees(){return -90*DistillerConstruction.turns(facing);}
    float itemLocalX(){return localX(sample.itemX(),sample.itemZ());}
    float itemLocalY(){return localY(sample.itemY());}
    float itemLocalZ(){return localZ(sample.itemX(),sample.itemZ());}

    interface Vertex {
        void emit(float x,float y,float z,float u,float v,float nx,float ny,float nz);
    }
    void geometry(Vertex emit){
        mesh(DistillerPreviewMesh.PRESS_HEAD,0,sample.headY(),emit);
        mesh(DistillerPreviewMesh.PRESS_RAM,0,sample.headY(),emit);
        mesh(DistillerPreviewMesh.PRESS_SHUTTLE,sample.shuttleX(),0,emit);
    }
    private void mesh(float[] v,float dx,float dy,Vertex emit){
        for(int i=0;i<v.length;i+=20){
            float ax=localX(v[i+5]+dx,v[i+7])-localX(v[i]+dx,v[i+2]);
            float ay=v[i+6]-v[i+1];
            float az=localZ(v[i+5]+dx,v[i+7])-localZ(v[i]+dx,v[i+2]);
            float bx=localX(v[i+10]+dx,v[i+12])-localX(v[i]+dx,v[i+2]);
            float by=v[i+11]-v[i+1];
            float bz=localZ(v[i+10]+dx,v[i+12])-localZ(v[i]+dx,v[i+2]);
            float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx;
            float norm=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            if(norm<=0) continue;
            nx/=norm;ny/=norm;nz/=norm;
            for(int j=i;j<i+20;j+=5){
                emit.emit(localX(v[j]+dx,v[j+2]),localY(v[j+1]+dy),localZ(v[j]+dx,v[j+2]),
                        v[j+3],v[j+4],nx,ny,nz);
            }
        }
    }
}
