package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

final class FabricAsphalt {
    private FabricAsphalt() {}

    static List<Item> register() {
        var asphalt = registerBlock(AsphaltBlocks.SMOOTH,
                new AsphaltSurface(FabricAsphaltIds.block(AsphaltBlocks.SMOOTH)));
        List<Block> cracked = new ArrayList<>();
        List<Item> items = new ArrayList<>();
        items.add(registerItem(AsphaltBlocks.SMOOTH, asphalt));
        for (String name : AsphaltBlocks.CRACKED_VARIANTS) {
            Block variant = registerBlock(name, new Block(FabricAsphaltIds.block(name)));
            cracked.add(variant);
            items.add(registerItem(name, variant));
        }
        var hot = registerBlock(AsphaltBlocks.HOT,
                new HotAsphaltBlock(FabricAsphaltIds.block(AsphaltBlocks.HOT), () -> asphalt, cracked::get));
        items.add(registerItem(AsphaltBlocks.HOT, hot));
        return List.copyOf(items);
    }

    private static Block registerBlock(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(name), block);
    }

    private static Item registerItem(String name, Block block) {
        return Registry.register(BuiltInRegistries.ITEM, FabricBitumenPlatform.id(name),
                new BlockItem(block, FabricAsphaltIds.item(name)));
    }
}
