package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoPlastic {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    private NeoPlastic() {}

    static List<Supplier<? extends Item>> register(IEventBus bus) {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        for (var variant : PlasticBlocks.ALL) {
            var block = BLOCKS.registerBlock(variant.id(), variant::create);
            items.add(ITEMS.registerSimpleBlockItem(block));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        return List.copyOf(items);
    }
}
