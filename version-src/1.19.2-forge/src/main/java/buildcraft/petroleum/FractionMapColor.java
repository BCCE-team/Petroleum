package buildcraft.petroleum;

import net.minecraft.world.level.material.MaterialColor;

final class FractionMapColor {
    private FractionMapColor() {}
    static MaterialColor of(PetroleumFraction fraction) {
        return switch (fraction) {
            case PETROLEUM_GAS -> MaterialColor.COLOR_LIGHT_GRAY;
            case NAPHTHA, KEROSENE_FRACTION -> MaterialColor.COLOR_YELLOW;
            case GAS_OIL -> MaterialColor.COLOR_ORANGE;
            case MAZUT -> MaterialColor.COLOR_BROWN;
        };
    }
}
