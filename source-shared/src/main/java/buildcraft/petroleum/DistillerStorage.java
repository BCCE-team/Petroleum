package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One tank per fluid port; all quantities are in 1/81 mB to preserve Fabric transfers. */
abstract class DistillerStorage extends DistillerStoragePersistence {
    static final int CAPACITY_MB = 16000, UNIT = 81, CAPACITY = CAPACITY_MB * UNIT;
    static final long MJ_CAPACITY = 1000_000_000L;
    static final int[] TANK_PARTS = {8, 107, 88, 75, 56, 43};
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private long energy;
    private int progress;
    private CrackingMode crackingMode=CrackingMode.FUEL;
    private String crackingBatch="";
    DistillerStorage(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }
    final boolean input() { MachineLayout layout=MachineLayout.of(getBlockState()); return layout!=null && getBlockState().getValue(AtmosphericDistillerBlock.PART)==layout.inputPart; }
    final boolean canExtractExternally() { return !input() || MachineLayout.of(getBlockState())==MachineLayout.CRACKER; }
    final long energyCapacity() {
        MachineLayout layout=MachineLayout.of(getBlockState());
        return layout!=null && getBlockState().getValue(AtmosphericDistillerBlock.PART)==layout.energyPart?MJ_CAPACITY:0;
    }
    final boolean available() { return !isRemoved() && getLevel()!=null && !getLevel().isClientSide(); }
    final Fluid fluid() { return fluid; }
    final int amount() { return amount; }
    final long energy() { return energy; }
    final int progress() { return progress; }
    private boolean crackingController() {return MachineLayout.of(getBlockState())==MachineLayout.CRACKER && energyCapacity()>0;}
    final CrackingMode crackingMode(){return crackingMode;}
    final boolean selectCrackingMode(CrackingMode mode){
        if(!available()||!crackingController()||mode==null)return false;
        if(crackingMode!=mode){
            crackingMode=mode;
            // A mode change cancels uncommitted progress. No feed or MJ has been debited.
            progress=0;crackingBatch="";
            setChanged();
        }
        return true;
    }
    final void prepareCrackingBatch(String feed){
        if(!crackingBatch.equals(feed)){
            progress=0;crackingBatch=feed;setChanged();
        }
    }
    @Override final String savedCrackingBatch(){return crackingController()?crackingBatch:"";}
    @Override final void restoreCrackingBatch(String feed){
        crackingBatch=crackingController()&&PetroleumFraction.byId(feed)!=null?feed:"";
        if(crackingController()&&crackingBatch.isEmpty())progress=0;
    }
    @Override final int savedCrackingMode(){return crackingController()?crackingMode.id:CrackingMode.FUEL.id;}
    @Override final void restoreCrackingMode(int id){crackingMode=crackingController()?CrackingMode.byId(id):CrackingMode.FUEL;}

    final void advanceProgress() { progress++; setChanged(); }
    // Called only after all batch participants have passed preflight, before change notifications.
    final void finishBatch() { finishBatch(DistillerProcessing.COST); }
    final void finishBatch(long cost) { energy -= cost; progress = 0; crackingBatch=""; }
    final void resetProgress() { if(progress!=0||!crackingBatch.isEmpty()){progress=0;crackingBatch="";setChanged();} }
    final boolean accepts(Fluid candidate) {
        if(!input() || candidate==Fluids.EMPTY) return false;
        if(MachineLayout.of(getBlockState())==MachineLayout.DISTILLER) return DistillerRegistry.isOil(candidate);
        return CrackingUnitProcessing.acceptsFeed(candidate);
    }
    final int insert(Fluid candidate, int offered, boolean execute) {
        if (!available() || !accepts(candidate) || offered <= 0 || (amount > 0 && fluid != candidate)) return 0;
        int n=Math.min(offered,CAPACITY-amount);
        if(execute && n>0) replaceContents(candidate,amount+n,true);
        return n;
    }
    final int extract(Fluid candidate, int requested, boolean execute) {
        if (!available() || fluid!=candidate || requested<=0) return 0;
        int n=Math.min(amount,requested);
        if(execute && n>0) replaceContents(fluid,amount-n,true);
        return n;
    }
    /** Internal production preflight. Output pipes may extract but may never insert. */
    final int produce(Fluid candidate,int offered,boolean execute) {
        if(!available() || input() || candidate==Fluids.EMPTY || offered<=0 || (amount>0 && candidate!=fluid)) return 0;
        int n=Math.min(offered,CAPACITY-amount);
        if(execute && n>0) replaceContents(candidate,amount+n,true);
        return n;
    }
    final void replaceContents(Fluid f,int n,boolean dirty) {
        amount=Math.max(0,Math.min(CAPACITY,n));
        fluid=amount==0?Fluids.EMPTY:f;
        if(dirty) setChanged();
    }
    final long receive(long offered,boolean execute) {
        if(!available() || energyCapacity()==0 || offered<=0) return 0;
        long n=Math.min(offered,energyCapacity()-energy);
        if(execute && n>0){energy+=n;setChanged();}
        return n;
    }
    @Override final String savedFluid(){return DistillerRegistry.name(fluid);}
    @Override final int savedAmount(){return amount;}
    @Override final long savedEnergy(){return energy;}
    @Override final int savedProgress(){return progress;}
    @Override final void restoreProgress(int ticks){progress=Math.max(0,Math.min(DistillerProcessing.TICKS-1,ticks));}
    @Override final void restore(String id,int n,long mj){
        Fluid f=DistillerRegistry.fluid(id);
        replaceContents(f,f==Fluids.EMPTY?0:n,false);
        energy=Math.max(0,Math.min(energyCapacity(),mj));
    }
}
