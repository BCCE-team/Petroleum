package buildcraft.petroleum;

import buildcraft.energy.tile.TileEngineIron_BC8;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

public final class EngineScraper {
    private EngineScraper(){}

    public static InteractionResult clean(TileEngineIron_BC8 engine,Player player,InteractionHand hand,BlockHitResult hit){
        if(player==null||hand==null)return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand);
        if(!DistillerWrench.scraper(stack))
            return InteractionResult.PASS;
        var level=engine.getLevel();
        if(level==null||!player.isAlive()||player.isSpectator()||!player.mayBuild()
                ||!level.mayInteract(player,engine.getBlockPos())||!player.mayUseItemAt(engine.getBlockPos(),hit.getDirection(),stack))
            return InteractionResult.FAIL;
        if(level.isClientSide())return InteractionResult.SUCCESS;
        ContaminatedEngine dirt=(ContaminatedEngine)engine;
        if(dirt.petroleum$getContamination()>0){
            dirt.petroleum$setContamination(0);
            engine.setChanged();
            if(!player.getAbilities().instabuild)damage(stack,player,hand);
            player.inventoryMenu.broadcastChanges();
        }
        return InteractionResult.SUCCESS;
    }

    private static void damage(ItemStack stack,Player player,InteractionHand hand){
        stack.hurtAndBreak(1,player, hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);
    }
}
