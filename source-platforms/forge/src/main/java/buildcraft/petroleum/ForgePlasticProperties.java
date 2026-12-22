package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;

final class ForgePlasticProperties {
    private ForgePlasticProperties() {}

    static BlockBehaviour.Properties create(PlasticBlocks.Material material) {
        return BlockBehaviour.Properties.of();
    }
}
