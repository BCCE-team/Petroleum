package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

final class ForgePlasticProperties {
    private ForgePlasticProperties() {}

    static BlockBehaviour.Properties create(PlasticBlocks.Material material) {
        return BlockBehaviour.Properties.of(switch (material) {
            case TRANSPARENT, CORRUGATED -> Material.GLASS;
            case LIGHTWEIGHT -> Material.WOOD;
            case STRONG, OBSIDIAN -> Material.STONE;
        });
    }
}
