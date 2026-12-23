package buildcraft.petroleum.mixin;

import buildcraft.petroleum.BagTooltipWeight;
import com.mojang.serialization.DataResult;
import net.minecraft.world.item.component.BundleContents;
import org.apache.commons.lang3.math.Fraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BundleContents.class)
abstract class BagTooltipWeightMixin implements BagTooltipWeight {
    @Unique private Fraction petroleum$limit;

    @Override
    public void petroleum$setLimit(Fraction limit) {
        petroleum$limit = limit;
    }

    @Inject(method = "weight", at = @At("RETURN"), cancellable = true)
    private void petroleum$displayWeight(CallbackInfoReturnable<DataResult<Fraction>> result) {
        if (petroleum$limit != null) result.setReturnValue(result.getReturnValue().map(weight -> weight.divideBy(petroleum$limit)));
    }
}
