package buildcraft.petroleum;

import net.minecraft.world.level.material.MapColor;

final class FractionMapColor {
    private FractionMapColor() {}
    static MapColor of(PetroleumFraction fraction) {
        return switch (fraction) {
            case PETROLEUM_GAS -> MapColor.COLOR_LIGHT_GRAY;
            case NAPHTHA, KEROSENE_FRACTION -> MapColor.COLOR_YELLOW;
            case GAS_OIL -> MapColor.COLOR_ORANGE;
            case MAZUT -> MapColor.COLOR_BROWN;
        };
    }
}
