package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockState;

/** Only Petroleum's transparent plastic variants need an inward surface at opaque walls. */
public final class PlasticFaceCulling {
    private PlasticFaceCulling() {}

    public static boolean isTransparentPlastic(BlockState state) {
        // Opaque blocks dominate the chunk mesh. Avoid a registry lookup for them.
        if (state.canOcclude()) return false;
        PlasticBlocks.Variant variant = PlasticBlocks.variant(state.getBlock());
        return variant != null && variant.material().transparent;
    }
}
