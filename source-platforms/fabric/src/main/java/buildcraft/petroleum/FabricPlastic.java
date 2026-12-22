package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class FabricPlastic {
    private FabricPlastic() {}

    static List<Item> register() {
        List<Item> items = new ArrayList<>();
        for (var variant : PlasticBlocks.ALL) {
            String name = variant.id();
            var id = FabricBitumenPlatform.id(name);
            var block = Registry.register(BuiltInRegistries.BLOCK, id,
                    variant.create(FabricAsphaltIds.blockProperties(name, BlockBehaviour.Properties.of())));
            items.add(Registry.register(BuiltInRegistries.ITEM, id, new BlockItem(block, FabricAsphaltIds.item(name))));
        }
        return List.copyOf(items);
    }
}
