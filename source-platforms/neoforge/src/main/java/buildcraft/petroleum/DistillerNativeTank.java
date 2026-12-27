package buildcraft.petroleum;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.minecraft.world.level.material.Fluid;
final class DistillerNativeTank extends SnapshotJournal<DistillerNativeTank.State> implements ResourceHandler<FluidResource> {
    record State(Fluid fluid,int amount){}
    private final AtmosphericDistillerPortEntity port;
    DistillerNativeTank(AtmosphericDistillerPortEntity port){this.port=port;}
    @Override protected State createSnapshot(){return new State(port.fluid(),port.amount());}
    @Override protected void revertToSnapshot(State s){port.replaceContents(s.fluid(),s.amount(),false);}
    @Override protected void onRootCommit(State s){port.setChanged();}
    public int size(){return 1;}
    public FluidResource getResource(int i){return i==0&&port.amount()>0?FluidResource.of(port.fluid()):FluidResource.EMPTY;}
    public long getAmountAsLong(int i){return i==0?port.amount()/DistillerStorage.UNIT:0;}
    public long getCapacityAsLong(int i,FluidResource r){return i==0?DistillerStorage.CAPACITY_MB:0;}
    public boolean isValid(int i,FluidResource r){return i==0&&!r.isEmpty()&&r.isComponentsPatchEmpty()&&port.accepts(r.getFluid());}
    public int insert(int i,FluidResource r,int n,TransactionContext tx){if(!isValid(i,r)||n<=0)return 0;
        int a=port.insert(r.getFluid(),Math.min(n,DistillerStorage.CAPACITY_MB)*DistillerStorage.UNIT,false)/DistillerStorage.UNIT;
        if(a>0 && tx!=null){updateSnapshots(tx);port.replaceContents(r.getFluid(),port.amount()+a*DistillerStorage.UNIT,false);}return a;}
    public int extract(int i,FluidResource r,int n,TransactionContext tx){if(i!=0||!port.canExtractExternally()||r.isEmpty()||!r.isComponentsPatchEmpty()||n<=0)return 0;
        int a=port.extract(r.getFluid(),Math.min(n,DistillerStorage.CAPACITY_MB)*DistillerStorage.UNIT,false)/DistillerStorage.UNIT;
        if(a>0 && tx!=null){updateSnapshots(tx);port.replaceContents(r.getFluid(),port.amount()-a*DistillerStorage.UNIT,false);}return a;}
}
