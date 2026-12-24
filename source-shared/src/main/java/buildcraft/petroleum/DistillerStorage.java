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
    DistillerStorage(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }
    final boolean input() { return getBlockState().getValue(AtmosphericDistillerBlock.PART) == TANK_PARTS[0]; }
    final boolean available() { return !isRemoved() && getLevel()!=null && !getLevel().isClientSide(); }
    final Fluid fluid() { return fluid; }
    final int amount() { return amount; }
    final long energy() { return energy; }
    final int progress() { return progress; }
    final void advanceProgress() { progress++; setChanged(); }
    // Called only after all batch participants have passed preflight, before change notifications.
    final void finishBatch() { energy -= DistillerProcessing.COST; progress = 0; }
    final boolean accepts(Fluid candidate) {
        return input() && !candidate.equals(Fluids.EMPTY) && DistillerRegistry.isOil(candidate);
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
        if(!available() || getBlockState().getValue(AtmosphericDistillerBlock.PART)!=AtmosphericDistillerBlock.ENERGY_PORT_PART || offered<=0) return 0;
        long n=Math.min(offered,MJ_CAPACITY-energy);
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
        energy=Math.max(0,Math.min(MJ_CAPACITY,mj));
    }
}
