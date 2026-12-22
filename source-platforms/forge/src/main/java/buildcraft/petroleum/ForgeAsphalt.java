package buildcraft.petroleum;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class ForgeAsphalt {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Petroleum.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);

    private ForgeAsphalt() {}

    static void register(IEventBus bus) {
        var asphalt = BLOCKS.register(AsphaltBlocks.SMOOTH, () -> new AsphaltSurface(ForgeAsphaltProperties.create(AsphaltBlocks.SMOOTH)));
        var cracked = BLOCKS.register(AsphaltBlocks.CRACKED, () -> new Block(ForgeAsphaltProperties.create(AsphaltBlocks.CRACKED)));
        var hot = BLOCKS.register(AsphaltBlocks.HOT,
                () -> new HotAsphaltBlock(ForgeAsphaltProperties.create(AsphaltBlocks.HOT), asphalt, cracked));
        item(AsphaltBlocks.SMOOTH, asphalt);
        item(AsphaltBlocks.CRACKED, cracked);
        item(AsphaltBlocks.HOT, hot);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private static void item(String name, RegistryObject<? extends Block> block) {
        ITEMS.register(name, () -> new BlockItem(block.get(), ForgePetroleumTab.itemProperties(new Item.Properties())));
    }
}
