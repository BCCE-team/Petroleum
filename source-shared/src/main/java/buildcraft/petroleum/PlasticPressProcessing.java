package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** One selected recipe batch with recipe-specific liquid plastic cost. All resources are committed together
 * after the complete mechanical cycle; previews cannot be extracted. */
final class PlasticPressProcessing {
    static final int TICKS=100;
    static final long COST=DistillerProcessing.COST;
    static final int DYE_PART=1, ADDITIVE_PART=3, OUTPUT_PART=9;
    private PlasticPressProcessing(){}
    static void tick(ServerLevel level,BlockPos position,BlockState state,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.PRESS;
        if(!controller.available()||controller.getLevel()!=level||MachineLayout.of(state)!=layout
                ||state.getValue(AtmosphericDistillerBlock.PART)!=layout.energyPart)return;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin=layout.originOf(position,layout.energyPart,facing);
        if(DistillerProcessing.port(level,origin,facing,layout,layout.energyPart)!=controller)return;
        boolean active=process(level,origin,facing,controller);
        if(!active)controller.resetPressBatch();
        DistillerProcessing.terminal(level,origin,facing,layout,active);
    }
    private static boolean process(ServerLevel level,BlockPos origin,Direction facing,AtmosphericDistillerPortEntity controller){
        var layout=MachineLayout.PRESS;
        int recipe=controller.pressRecipe();
        if(!PlasticPressRecipes.valid(recipe)||controller.energy()<COST)return false;
        int batch=PlasticPressRecipes.plasticCostMb(recipe)*DistillerStorage.UNIT;
        var input=DistillerProcessing.port(level,origin,facing,layout,layout.inputPart);
        var dye=DistillerProcessing.port(level,origin,facing,layout,DYE_PART);
        var additive=DistillerProcessing.port(level,origin,facing,layout,ADDITIVE_PART);
        var output=DistillerProcessing.port(level,origin,facing,layout,OUTPUT_PART);
        if(input==null||dye==null||additive==null||output==null
                ||input.amount()<batch||!input.accepts(input.fluid())
                ||!DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;
        ItemStack dyeStack=dye.productStack(), additiveStack=additive.productStack();
        boolean usesDye=PlasticPressRecipes.acceptsDye(recipe)&&!dyeStack.isEmpty();
        int obsidianCost=PlasticPressRecipes.obsidianCost(recipe);
        if(usesDye&&!PlasticPressRecipes.isDye(dyeStack)||!PlasticPressRecipes.hasAdditive(recipe,additiveStack))return false;
        ItemStack result=PlasticPressRecipes.stack(recipe,dyeStack), old=output.productStack();
        if(result.isEmpty()||result.getCount()>result.getMaxStackSize()||!old.isEmpty()&&(!BundleStorage.sameItem(old,result)||old.getCount()+result.getCount()>old.getMaxStackSize()))return false;

        // A changed recipe selection or changed color resets the unpaid batch, so the preview
        // and eventual output are always the same object. An unused additive/dye is ignored.
        controller.preparePressBatch(result);
        if(controller.progress()+1<TICKS){controller.advancePressProgress();return true;}

        // Preflight has passed. All five participants are mutated before notification.
        input.replaceContents(input.fluid(),input.amount()-batch,false);
        if(usesDye){dyeStack.shrink(1);dye.replaceProduct(dyeStack,false);}
        if(obsidianCost>0){additiveStack.shrink(obsidianCost);additive.replaceProduct(additiveStack,false);}
        ItemStack produced=old.isEmpty()?result:old;
        if(!old.isEmpty())produced.grow(result.getCount());
        output.replaceProduct(produced,false);
        controller.finishPressBatch(COST);
        input.setChanged();
        dye.setChanged();
        additive.setChanged();
        output.setChanged();
        controller.setChanged();
        controller.syncPress();
        return true;
    }
}
