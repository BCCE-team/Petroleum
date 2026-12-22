package buildcraft.petroleum;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgePlastic {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Petroleum.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);

    private ForgePlastic() {}

    static void register(IEventBus bus) {
        for (var variant : PlasticBlocks.ALL) {
            var block = BLOCKS.register(variant.id(), () -> variant.create(ForgePlasticProperties.create(variant.material())));
            ITEMS.register(variant.id(), () -> new BlockItem(block.get(), ForgePetroleumTab.itemProperties(new Item.Properties())));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
