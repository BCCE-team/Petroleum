package buildcraft.petroleum;

import buildcraft.energy.fluid.BCFluidType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;

/** The native BCCE gas type preserves its loader-specific entity physics without seasonal conversion. */
final class NeoGasType {
    private NeoGasType() {}

    static BCFluidType create(PetroleumFraction fraction) {
        return new BCFluidType(FluidType.Properties.create()
            .descriptionId("fluid_type." + Petroleum.ID + "." + fraction.id)
            .density(fraction.density).viscosity(fraction.viscosity).temperature(fraction.temperature)
            .canSwim(false).supportsBoating(false).canConvertToSource(false).rarity(Rarity.UNCOMMON)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY),
            ResourceLocation.fromNamespaceAndPath(Petroleum.ID, fraction.stillSprite()),
            ResourceLocation.fromNamespaceAndPath(Petroleum.ID, fraction.flowSprite()),
            0xFFFFFFFF, fraction.fogColor, fraction.fogEnd);
    }
}
