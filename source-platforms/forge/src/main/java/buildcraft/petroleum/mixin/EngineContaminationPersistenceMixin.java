package buildcraft.petroleum.mixin;

import buildcraft.energy.tile.TileEngineIron_BC8;
import buildcraft.petroleum.ContaminatedEngine;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 1.19.2 and 1.20.1 use the native CompoundTag overrides. */
@Mixin(value=TileEngineIron_BC8.class,remap=false)
public abstract class EngineContaminationPersistenceMixin {
    @Inject(method={"saveAdditional","m_183515_"},at=@At("TAIL"),remap=false)
    private void petroleum$save(CompoundTag data,CallbackInfo ci){
        data.putInt(ContaminatedEngine.NBT_KEY,((ContaminatedEngine)this).petroleum$getContamination());
    }
    @Inject(method={"load","m_142466_"},at=@At("TAIL"),remap=false)
    private void petroleum$load(CompoundTag data,CallbackInfo ci){
        ((ContaminatedEngine)this).petroleum$setContamination(data.getInt(ContaminatedEngine.NBT_KEY));
    }
}
