package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

final class ForgeAsphaltProperties {
    private ForgeAsphaltProperties() {}

    static BlockBehaviour.Properties create(String name) {
        return AsphaltBlocks.configure(name, BlockBehaviour.Properties.of(Material.STONE));
    }
}
