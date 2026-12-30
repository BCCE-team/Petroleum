package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Batch vacuum distillation. Reuses BCCE's hot residue, never registers a duplicate. */
final class VacuumDistillerProcessing {
    static final int TICKS=DistillerProcessing.TICKS;
    static final long COST=DistillerProcessing.COST;
    static final int INPUT_MB=1000, GAS_OIL_MB=500, RESIDUE_MB=500;
    static final String GAS_OIL_ID=Petroleum.ID+":vacuum_gas_oil";
    static final String RESIDUE_ID="buildcraftenergy:oil_residue_heat_1";
    static final int[] TANK_PARTS={6,11,23};
    private VacuumDistillerProcessing(){}
    static AtmosphericDistillerPortEntity port(Level level,BlockPos origin,Direction facing,int part){
        return DistillerProcessing.port(level,origin,facing,MachineLayout.VACUUM,part);
    }
    private static Fluid exactFluid(String id){
        Fluid f=DistillerRegistry.fluid(id);
        return f!=null&&f!=Fluids.EMPTY&&id.equals(DistillerRegistry.name(f))?f:Fluids.EMPTY;
    }
    static void tick(ServerLevel level,BlockPos position,BlockState state,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.VACUUM;
        if(!controller.available()||controller.getLevel()!=level||MachineLayout.of(state)!=layout
                ||state.getValue(AtmosphericDistillerBlock.PART)!=layout.energyPart)return;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin=layout.originOf(position,layout.energyPart,facing);
        if(port(level,origin,facing,layout.energyPart)!=controller)return;
        DistillerProcessing.terminal(level,origin,facing,layout,process(level,origin,facing,controller));
    }
    private static boolean process(ServerLevel level,BlockPos origin,Direction facing,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.VACUUM;
        var input=port(level,origin,facing,TANK_PARTS[0]);
        if(input==null||!input.accepts(input.fluid())){controller.resetProgress();return false;}
        int in=INPUT_MB*DistillerStorage.UNIT, a=GAS_OIL_MB*DistillerStorage.UNIT, b=RESIDUE_MB*DistillerStorage.UNIT;
        if(controller.energy()<COST||input.amount()<in)return false;
        var gasOil=port(level,origin,facing,TANK_PARTS[1]);
        var residue=port(level,origin,facing,TANK_PARTS[2]);
        Fluid first=exactFluid(GAS_OIL_ID),second=exactFluid(RESIDUE_ID);
        if(gasOil==null||residue==null||first==Fluids.EMPTY||second==Fluids.EMPTY
                ||gasOil.produce(first,a,false)!=a||residue.produce(second,b,false)!=b
                ||!DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;
        if(controller.progress()+1<TICKS){controller.advanceProgress();return true;}
        input.replaceContents(input.fluid(),input.amount()-in,false);
        gasOil.replaceContents(first,gasOil.amount()+a,false);
        residue.replaceContents(second,residue.amount()+b,false);
        controller.finishBatch(COST);
        input.setChanged();gasOil.setChanged();residue.setChanged();controller.setChanged();
        return true;
    }
}
