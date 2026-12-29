package buildcraft.petroleum;

import net.minecraft.world.level.material.MapColor;

final class FractionMapColor {
    private FractionMapColor() {}
    static MapColor of(PetroleumFraction fraction) {
        return switch (fraction) {
            case LIQUID_PLASTIC -> MapColor.SNOW;
            case PETROLEUM_GAS, POLYMER_FEEDSTOCK -> MapColor.COLOR_LIGHT_GRAY;
            case NAPHTHA, KEROSENE_FRACTION, KEROSENE, CLEANED_KEROSENE, DEEP_CLEANED_KEROSENE, AI_92, AI_92_EURO_3, AI_92_EURO_5 -> MapColor.COLOR_YELLOW;
            case GAS_OIL, DIESEL, DIESEL_EURO_3, DIESEL_EURO_5 -> MapColor.COLOR_ORANGE;
            case AI_95, AI_95_EURO_3, AI_95_EURO_5 -> MapColor.COLOR_LIGHT_GREEN;
            case AI_98, AI_98_EURO_3, AI_98_EURO_5 -> MapColor.COLOR_PINK;
            case MAZUT, VACUUM_GAS_OIL -> MapColor.COLOR_BROWN;
        };
    }
}
