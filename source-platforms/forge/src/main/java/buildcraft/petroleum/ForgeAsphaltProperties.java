package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;

final class ForgeAsphaltProperties {
    private ForgeAsphaltProperties() {}

    static BlockBehaviour.Properties create(String name) {
        return AsphaltBlocks.configure(name, BlockBehaviour.Properties.of());
    }
}
