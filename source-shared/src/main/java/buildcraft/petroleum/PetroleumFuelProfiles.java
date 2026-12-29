package buildcraft.petroleum;

import buildcraft.api.v2.content.BuildCraftContent;
import buildcraft.api.v2.content.ContentRegistrar;
import buildcraft.api.v2.fuels.FluidSelector;
import buildcraft.api.v2.fuels.FuelProfile;

/** Register the addon fuels using BuildCraft's authoritative combustion API.
 * Power is in MJ/t and total energy is per 1000 mB; all listed ratios are exact.
 * Refinement tiers inherit the base grade until distinct values are configured.
 * No unrequested combustion residue or engine fouling is introduced here.
 */
final class PetroleumFuelProfiles {
    private static final long MICRO_MJ = 1_000_000L;

    private PetroleumFuelProfiles() {}

    static void register() {
        ContentRegistrar content=BuildCraftContent.addon(Petroleum.ID);
        register(content,5,40_000,PetroleumFraction.PETROLEUM_GAS);
        register(content,4,80_000,PetroleumFraction.AI_92,PetroleumFraction.AI_92_EURO_3,PetroleumFraction.AI_92_EURO_5);
        register(content,5,75_000,PetroleumFraction.AI_95,PetroleumFraction.AI_95_EURO_3,PetroleumFraction.AI_95_EURO_5);
        register(content,8,64_000,PetroleumFraction.AI_98,PetroleumFraction.AI_98_EURO_3,PetroleumFraction.AI_98_EURO_5);
        register(content,6,48_000,PetroleumFraction.KEROSENE,PetroleumFraction.CLEANED_KEROSENE,PetroleumFraction.DEEP_CLEANED_KEROSENE);
        register(content,2,120_000,PetroleumFraction.DIESEL,PetroleumFraction.DIESEL_EURO_3,PetroleumFraction.DIESEL_EURO_5);
        register(content,1,80_000,PetroleumFraction.MAZUT);
    }

    private static void register(ContentRegistrar content,int powerMjPerTick,int totalMj,PetroleumFraction... fractions) {
        if(powerMjPerTick<=0||totalMj<=0||totalMj%powerMjPerTick!=0)
            throw new IllegalArgumentException("Fuel energy must be an exact number of burn ticks");
        int burnTicks=totalMj/powerMjPerTick;
        for(PetroleumFraction fraction:fractions){
            var fluidId=content.id(fraction.id);
            content.fuel("fuel/"+fraction.id,FuelProfile.clean(FluidSelector.fluid(fluidId),
                    Math.multiplyExact((long)powerMjPerTick,MICRO_MJ),burnTicks));
        }
    }
}
