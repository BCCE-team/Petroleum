package buildcraft.petroleum;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class FabricAsphaltIds {
    private FabricAsphaltIds() {}

    static BlockBehaviour.Properties block(String name) {
        return AsphaltBlocks.configure(name, BlockBehaviour.Properties.of());
    }

    static Item.Properties item(String name) {
        return new Item.Properties();
    }

    static BlockBehaviour.Properties blockProperties(String name, BlockBehaviour.Properties properties) {
        return properties;
    }
}
