package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One bucket of polymer feedstock becomes two buckets of liquid plastic. */
final class PolymerizationProcessing {
    static final int TICKS=DistillerProcessing.TICKS;
    static final long COST=DistillerProcessing.COST; // 800 MJ per bucket, 200 ticks
    static final int INPUT_BATCH=1000*DistillerStorage.UNIT, OUTPUT_BATCH=2000*DistillerStorage.UNIT;

    private PolymerizationProcessing(){}

    static void tick(ServerLevel level,BlockPos position,BlockState state,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.POLYMERIZER;
        if(!controller.available()||controller.getLevel()!=level||MachineLayout.of(state)!=layout
                ||state.getValue(AtmosphericDistillerBlock.PART)!=layout.energyPart)return;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin=layout.originOf(position,layout.energyPart,facing);
        if(DistillerProcessing.port(level,origin,facing,layout,layout.energyPart)!=controller)return;
        DistillerProcessing.terminal(level,origin,facing,layout,process(level,origin,facing,controller));
    }

    private static boolean process(ServerLevel level,BlockPos origin,Direction facing,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.POLYMERIZER;
        var input=DistillerProcessing.port(level,origin,facing,layout,layout.inputPart);
        if(input==null)return false;
        if(!input.accepts(input.fluid())){controller.resetProgress();return false;}
        if(controller.energy()<COST||input.amount()<INPUT_BATCH)return false;

        var output=DistillerProcessing.port(level,origin,facing,layout,9);
        String id=Petroleum.ID+":"+PetroleumFraction.LIQUID_PLASTIC.id;
        Fluid plastic=DistillerRegistry.fluid(id);
        if(output==null||plastic==null||plastic==Fluids.EMPTY||!id.equals(DistillerRegistry.name(plastic))
                ||output.produce(plastic,OUTPUT_BATCH,false)!=OUTPUT_BATCH
                ||!DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;

        if(controller.progress()+1<TICKS){controller.advanceProgress();return true;}
        // Preflight succeeded. Change all three participants before sending any notification.
        input.replaceContents(input.fluid(),input.amount()-INPUT_BATCH,false);
        output.replaceContents(plastic,output.amount()+OUTPUT_BATCH,false);
        controller.finishBatch(COST);
        input.setChanged();
        output.setChanged();
        controller.setChanged();
        return true;
    }
}
