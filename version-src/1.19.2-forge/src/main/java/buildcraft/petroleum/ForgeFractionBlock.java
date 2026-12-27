package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

final class ForgeFractionBlock {
    private ForgeFractionBlock() {}

    static BlockBehaviour.Properties properties(PetroleumFraction fraction) {
        return BlockBehaviour.Properties.of(Material.WATER, FractionMapColor.of(fraction))
            .speedFactor(fraction.isGas() ? 1.0F : LiquidSurfaceSpeed.NEUTRAL)
            .noCollission().strength(100.0F).noLootTable();
    }
}
