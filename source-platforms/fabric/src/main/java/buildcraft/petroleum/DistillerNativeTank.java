package buildcraft.petroleum;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.level.material.Fluid;
final class DistillerNativeTank extends SnapshotParticipant<DistillerNativeTank.State> implements SingleSlotStorage<FluidVariant> {
    record State(Fluid fluid,int amount){}
    private final AtmosphericDistillerPortEntity port;
    DistillerNativeTank(AtmosphericDistillerPortEntity port){this.port=port;}
    @Override protected State createSnapshot(){return new State(port.fluid(),port.amount());}
    @Override protected void readSnapshot(State s){port.replaceContents(s.fluid(),s.amount(),false);}
    @Override protected void onFinalCommit(){port.setChanged();}
    public boolean isResourceBlank(){return port.amount()==0;}
    public FluidVariant getResource(){return FluidVariant.of(port.fluid());}
    public long getAmount(){return port.amount();}
    public long getCapacity(){return DistillerStorage.CAPACITY;}
    public boolean supportsInsertion(){return port.input();}
    public boolean supportsExtraction(){return port.canExtractExternally();}
    public long insert(FluidVariant r,long n,TransactionContext tx){if(r.isBlank()||!r.equals(FluidVariant.of(r.getFluid()))||n<=0)return 0;
        int a=port.insert(r.getFluid(),(int)Math.min(n,DistillerStorage.CAPACITY),false);
        if(a>0){updateSnapshots(tx);port.replaceContents(r.getFluid(),port.amount()+a,false);}return a;}
    public long extract(FluidVariant r,long n,TransactionContext tx){if(!port.canExtractExternally()||r.isBlank()||!r.equals(FluidVariant.of(r.getFluid()))||n<=0)return 0;
        int a=port.extract(r.getFluid(),(int)Math.min(n,DistillerStorage.CAPACITY),false);
        if(a>0){updateSnapshots(tx);port.replaceContents(r.getFluid(),port.amount()-a,false);}return a;}
}
