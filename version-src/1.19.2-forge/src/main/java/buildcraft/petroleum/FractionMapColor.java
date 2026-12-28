package buildcraft.petroleum;

import net.minecraft.world.level.material.MaterialColor;

final class FractionMapColor {
    private FractionMapColor() {}
    static MaterialColor of(PetroleumFraction fraction) {
        return switch (fraction) {
            case LIQUID_PLASTIC -> MaterialColor.SNOW;
            case PETROLEUM_GAS, POLYMER_FEEDSTOCK -> MaterialColor.COLOR_LIGHT_GRAY;
            case NAPHTHA, KEROSENE_FRACTION, AI_92 -> MaterialColor.COLOR_YELLOW;
            case GAS_OIL -> MaterialColor.COLOR_ORANGE;
            case AI_95 -> MaterialColor.COLOR_LIGHT_GREEN;
            case AI_98 -> MaterialColor.COLOR_PINK;
            case MAZUT, VACUUM_GAS_OIL -> MaterialColor.COLOR_BROWN;
        };
    }
}
