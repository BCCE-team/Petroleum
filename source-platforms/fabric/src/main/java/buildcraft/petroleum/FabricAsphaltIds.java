package buildcraft.petroleum;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class FabricAsphaltIds {
    private FabricAsphaltIds() {}

    static BlockBehaviour.Properties block(String name) {
        return AsphaltBlocks.configure(name, BlockBehaviour.Properties.of()).setId(ResourceKey.create(Registries.BLOCK, FabricBitumenPlatform.id(name)));
    }

    static Item.Properties item(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, FabricBitumenPlatform.id(name)));
    }
}
