package buildcraft.petroleum.mixin;

import buildcraft.lib.engine.TileEngineBase_BC8;
import buildcraft.lib.gui.BuildCraftGui;
import buildcraft.lib.gui.ledger.LedgerEngine;
import buildcraft.lib.gui.ledger.Ledger_Neptune;
import buildcraft.petroleum.ContaminatedEngine;
import buildcraft.petroleum.EngineContamination;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Add synchronized contamination and efficiency to the existing power ledger. */
@Mixin(value=LedgerEngine.class,remap=false)
public abstract class EngineContaminationLedgerMixin extends Ledger_Neptune {
    protected EngineContaminationLedgerMixin(BuildCraftGui gui,int colour,boolean expand){super(gui,colour,expand);}
    @Inject(method="<init>",at=@At("TAIL"),remap=false)
    private void petroleum$addStats(BuildCraftGui gui,TileEngineBase_BC8 engine,boolean expand,CallbackInfo ci){
        if(!(engine instanceof ContaminatedEngine dirt))return;
        appendText(Component.translatable("gui.buildcraftpetroleum.engine.contamination"),0xFFAAAFB8).setDropShadow(true);
        appendText(()->Component.literal(String.format(Locale.ROOT,"%.1f%%",dirt.petroleum$getContamination()/10000.0)),0xFF000000);
        appendText(Component.translatable("gui.buildcraftpetroleum.engine.efficiency"),0xFFAAAFB8).setDropShadow(true);
        appendText(()->Component.literal(String.format(Locale.ROOT,"%.1f%%",EngineContamination.efficiency(dirt.petroleum$getContamination())/10000.0)),0xFF000000);
        calculateMaxSize();
    }
}
