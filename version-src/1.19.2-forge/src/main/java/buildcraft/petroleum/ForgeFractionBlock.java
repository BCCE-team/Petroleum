package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

final class ForgeFractionBlock {
    private ForgeFractionBlock() {}

    static BlockBehaviour.Properties properties(PetroleumFraction fraction) {
        return BlockBehaviour.Properties.of(Material.WATER, FractionMapColor.of(fraction))
            .noCollission().strength(100.0F).noLootTable();
    }
}
