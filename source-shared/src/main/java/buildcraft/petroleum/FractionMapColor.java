package buildcraft.petroleum;

import net.minecraft.world.level.material.MapColor;

final class FractionMapColor {
    private FractionMapColor() {}
    static MapColor of(PetroleumFraction fraction) {
        return switch (fraction) {
            case LIQUID_PLASTIC -> MapColor.SNOW;
            case PETROLEUM_GAS, POLYMER_FEEDSTOCK -> MapColor.COLOR_LIGHT_GRAY;
            case NAPHTHA, KEROSENE_FRACTION, AI_92 -> MapColor.COLOR_YELLOW;
            case GAS_OIL -> MapColor.COLOR_ORANGE;
            case AI_95 -> MapColor.COLOR_LIGHT_GREEN;
            case AI_98 -> MapColor.COLOR_PINK;
            case MAZUT, VACUUM_GAS_OIL -> MapColor.COLOR_BROWN;
        };
    }
}
