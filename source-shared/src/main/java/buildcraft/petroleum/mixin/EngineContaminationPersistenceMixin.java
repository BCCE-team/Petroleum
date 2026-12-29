package buildcraft.petroleum.mixin;

import buildcraft.energy.tile.TileEngineIron_BC8;
import buildcraft.lib.compat.minecraft.persistence.BCValueInput;
import buildcraft.lib.compat.minecraft.persistence.BCValueOutput;
import buildcraft.petroleum.ContaminatedEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=TileEngineIron_BC8.class,remap=false)
public abstract class EngineContaminationPersistenceMixin {
    @Inject(method="writeData",at=@At("TAIL"),remap=false)
    private void petroleum$save(BCValueOutput data,CallbackInfo ci){
        data.writeInt(ContaminatedEngine.NBT_KEY,((ContaminatedEngine)this).petroleum$getContamination());
    }
    @Inject(method="readData",at=@At("TAIL"),remap=false)
    private void petroleum$load(BCValueInput data,CallbackInfo ci){
        ((ContaminatedEngine)this).petroleum$setContamination(data.readInt(ContaminatedEngine.NBT_KEY));
    }
}
