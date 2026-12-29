package buildcraft.petroleum;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One feed tank, one product tank, and a sulfur stack. Commit all resources together. */
final class FuelPurifierProcessing {
    static final int TICKS=DistillerProcessing.TICKS;
    static final long COST=DistillerProcessing.COST; // 800 MJ per 1000 mB, 200 ticks
    static final int INPUT_BATCH=1000*DistillerStorage.UNIT, OUTPUT_PART=9;
    record Recipe(PetroleumFraction feed,PetroleumFraction output,int outputMb,int sulfur){
        Recipe{
            if(feed==null||output==null||feed==output||outputMb<=0||outputMb>1000||sulfur<=0)
                throw new IllegalArgumentException("Invalid fuel purifier recipe");
        }
    }

    private static final List<Recipe> RECIPES=List.of(
            new Recipe(PetroleumFraction.AI_92,PetroleumFraction.AI_92_EURO_3,950,2),
            new Recipe(PetroleumFraction.AI_92_EURO_3,PetroleumFraction.AI_92_EURO_5,980,1),
            new Recipe(PetroleumFraction.AI_95,PetroleumFraction.AI_95_EURO_3,950,2),
            new Recipe(PetroleumFraction.AI_95_EURO_3,PetroleumFraction.AI_95_EURO_5,980,1),
            new Recipe(PetroleumFraction.AI_98,PetroleumFraction.AI_98_EURO_3,950,2),
            new Recipe(PetroleumFraction.AI_98_EURO_3,PetroleumFraction.AI_98_EURO_5,980,1),
            new Recipe(PetroleumFraction.GAS_OIL,PetroleumFraction.DIESEL,950,2),
            new Recipe(PetroleumFraction.DIESEL,PetroleumFraction.DIESEL_EURO_3,950,3),
            new Recipe(PetroleumFraction.DIESEL_EURO_3,PetroleumFraction.DIESEL_EURO_5,980,1),
            new Recipe(PetroleumFraction.KEROSENE_FRACTION,PetroleumFraction.KEROSENE,950,1),
            new Recipe(PetroleumFraction.KEROSENE,PetroleumFraction.CLEANED_KEROSENE,950,1),
            new Recipe(PetroleumFraction.CLEANED_KEROSENE,PetroleumFraction.DEEP_CLEANED_KEROSENE,980,1));

    private FuelPurifierProcessing(){}
    static List<Recipe> recipes(){return RECIPES;}
    static Recipe recipe(PetroleumFraction feed){
        if(feed==null)return null;
        for(var r:RECIPES)if(r.feed()==feed)return r;
        return null;
    }
    static boolean acceptsFeed(Fluid f){return recipe(PetroleumFraction.byFluidId(DistillerRegistry.name(f)))!=null;}

    static void tick(ServerLevel level,BlockPos position,BlockState state,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.PURIFIER;
        if(!controller.available()||controller.getLevel()!=level||MachineLayout.of(state)!=layout
                ||state.getValue(AtmosphericDistillerBlock.PART)!=layout.energyPart)return;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin=layout.originOf(position,layout.energyPart,facing);
        if(DistillerProcessing.port(level,origin,facing,layout,layout.energyPart)!=controller)return;
        DistillerProcessing.terminal(level,origin,facing,layout,process(level,origin,facing,controller));
    }

    private static boolean process(ServerLevel level,BlockPos origin,Direction facing,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.PURIFIER;
        var input=DistillerProcessing.port(level,origin,facing,layout,layout.inputPart);
        if(input==null)return false;
        Recipe recipe=recipe(PetroleumFraction.byFluidId(DistillerRegistry.name(input.fluid())));
        if(recipe==null){controller.resetProgress();return false;}
        // Re-use the persisted feed discriminator shared by fuel-processing machines.
        controller.prepareCrackingBatch(recipe.feed().id);
        if(controller.energy()<COST||!input.accepts(input.fluid())||input.amount()<INPUT_BATCH)return false;
        var output=DistillerProcessing.port(level,origin,facing,layout,OUTPUT_PART);
        String id=Petroleum.ID+":"+recipe.output().id;
        Fluid fluid=DistillerRegistry.fluid(id);
        int amount=recipe.outputMb()*DistillerStorage.UNIT;
        if(output==null||fluid==null||fluid==Fluids.EMPTY||!id.equals(DistillerRegistry.name(fluid))
                ||output.produce(fluid,amount,false)!=amount
                ||!DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;

        ItemStack sulfur=new ItemStack(FuelPurifierContent.sulfur(),recipe.sulfur()),old=output.productStack();
        if(sulfur.isEmpty()||sulfur.getCount()>sulfur.getMaxStackSize()
                ||!old.isEmpty()&&(!BundleStorage.sameItem(old,sulfur)||old.getCount()+sulfur.getCount()>old.getMaxStackSize()))return false;
        if(controller.progress()+1<TICKS){controller.advanceProgress();return true;}

        // All resource and structure checks passed. Do not send a change notification
        // until feed, fluid product, sulfur, and energy have all been committed.
        if(!old.isEmpty()){old.grow(sulfur.getCount());sulfur=old;}
        input.replaceContents(input.fluid(),input.amount()-INPUT_BATCH,false);
        output.replaceContents(fluid,output.amount()+amount,false);
        output.replaceProduct(sulfur,false);
        controller.finishBatch(COST);
        input.setChanged();
        output.setChanged();
        controller.setChanged();
        return true;
    }
}
