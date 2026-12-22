package buildcraft.petroleum;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoAsphalt {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    private NeoAsphalt() {}

    static List<? extends Supplier<? extends Item>> register(IEventBus bus) {
        var asphalt = BLOCKS.registerBlock(AsphaltBlocks.SMOOTH,
                props -> new AsphaltSurface(AsphaltBlocks.configure(AsphaltBlocks.SMOOTH, props)));
        var cracked = BLOCKS.registerBlock(AsphaltBlocks.CRACKED,
                props -> new Block(AsphaltBlocks.configure(AsphaltBlocks.CRACKED, props)));
        var hot = BLOCKS.registerBlock(AsphaltBlocks.HOT,
                props -> new HotAsphaltBlock(AsphaltBlocks.configure(AsphaltBlocks.HOT, props), asphalt, cracked));
        var asphaltItem = ITEMS.registerSimpleBlockItem(asphalt);
        var crackedItem = ITEMS.registerSimpleBlockItem(cracked);
        var hotItem = ITEMS.registerSimpleBlockItem(hot);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        return List.of(asphaltItem, crackedItem, hotItem);
    }
}
