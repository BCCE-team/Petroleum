package buildcraft.petroleum.mixin;

import buildcraft.energy.tile.TileEngineIron_BC8;
import buildcraft.lib.net.BCNetworkSide;
import buildcraft.lib.net.BCPacketContext;
import buildcraft.petroleum.ContaminatedEngine;
import buildcraft.petroleum.EngineContamination;
import buildcraft.petroleum.EngineScraper;
import buildcraft.petroleum.EngineFuelLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Extend the real BCCE engine rather than registering a second engine or draining fuel ourselves. */
@Mixin(value=TileEngineIron_BC8.class,remap=false)
public abstract class EngineContaminationMixin implements ContaminatedEngine {
    @Unique private int petroleum$contamination;
    @Unique private int petroleum$beforeBurn;
    @Unique private String petroleum$burningFluid;
    @Unique private boolean petroleum$accounted;

    @Override public int petroleum$getContamination(){return petroleum$contamination;}
    @Override public void petroleum$setContamination(int value){petroleum$contamination=EngineContamination.clamp(value);}

    @Unique private TileEngineIron_BC8 petroleum$engine(){return (TileEngineIron_BC8)(Object)this;}

    @Inject(method="burn",at=@At("HEAD"),cancellable=true,remap=false)
    private void petroleum$startBurn(CallbackInfo ci){
        TileEngineIron_BC8 engine=petroleum$engine();
        petroleum$beforeBurn=engine.tankFuel.getFluidAmount();
        var fluid=engine.tankFuel.getFluid();
        petroleum$burningFluid=fluid==null||fluid.isEmpty()?null:EngineFuelLookup.id(fluid.getFluid());
        petroleum$accounted=false;
        if(petroleum$contamination>=EngineContamination.SCALE&&engine.isRedstonePowered){
            engine.currentOutput=0;
            petroleum$accounted=true;
            ci.cancel();
        }
    }

    @Unique private void petroleum$accountFuel(){
        if(petroleum$accounted)return;
        petroleum$accounted=true;
        TileEngineIron_BC8 engine=petroleum$engine();
        int consumed=Math.max(0,petroleum$beforeBurn-engine.tankFuel.getFluidAmount());
        int next=EngineContamination.accumulate(petroleum$contamination,petroleum$burningFluid,consumed);
        if(next!=petroleum$contamination){petroleum$contamination=next;engine.setChanged();}
    }

    @ModifyArg(method="burn",at=@At(value="INVOKE",target="Lbuildcraft/energy/tile/TileEngineIron_BC8;addPower(J)V",remap=false),index=0,remap=false)
    private long petroleum$reduceOutput(long nominal){
        petroleum$accountFuel();
        long reduced=EngineContamination.output(nominal,petroleum$contamination);
        petroleum$engine().currentOutput=reduced;
        return reduced;
    }

    @Inject(method="burn",at=@At("RETURN"),remap=false)
    private void petroleum$finishBurn(CallbackInfo ci){petroleum$accountFuel();}

    @Inject(method="getCurrentOutput",at=@At("RETURN"),cancellable=true,remap=false)
    private void petroleum$nominalOutput(CallbackInfoReturnable<Long> cir){
        cir.setReturnValue(EngineContamination.output(cir.getReturnValue(),petroleum$contamination));
    }

    @Inject(method="isBurning",at=@At("RETURN"),cancellable=true,remap=false)
    private void petroleum$clogged(CallbackInfoReturnable<Boolean> cir){
        if(petroleum$contamination>=EngineContamination.SCALE)cir.setReturnValue(false);
    }

    @Inject(method="onActivated",at=@At("HEAD"),cancellable=true,remap=false)
    private void petroleum$scrape(Player player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> cir){
        InteractionResult result=EngineScraper.clean(petroleum$engine(),player,hand,hit);
        if(result!=InteractionResult.PASS)cir.setReturnValue(result);
    }

    // Extend BCCE's own GUI packets on both endpoints. No per-tick broadcast or extra packets.
    @Inject(method="writePayload",at=@At("TAIL"),remap=false)
    private void petroleum$writeGui(int id,FriendlyByteBuf buffer,BCNetworkSide side,CallbackInfo ci){
        if(side==BCNetworkSide.SERVER&&(id==TileEngineIron_BC8.NET_GUI_DATA||id==TileEngineIron_BC8.NET_GUI_TICK))
            buffer.writeInt(petroleum$contamination);
    }
    @Inject(method="readPayload",at=@At("TAIL"),remap=false)
    private void petroleum$readGui(int id,FriendlyByteBuf buffer,BCNetworkSide side,BCPacketContext context,CallbackInfo ci){
        if(side==BCNetworkSide.CLIENT&&(id==TileEngineIron_BC8.NET_GUI_DATA||id==TileEngineIron_BC8.NET_GUI_TICK))
            petroleum$setContamination(buffer.readInt());
    }
}
