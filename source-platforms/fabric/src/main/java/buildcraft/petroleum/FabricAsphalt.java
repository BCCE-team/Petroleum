package buildcraft.petroleum;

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
        var cracked = registerBlock(AsphaltBlocks.CRACKED,
                new Block(FabricAsphaltIds.block(AsphaltBlocks.CRACKED)));
        var hot = registerBlock(AsphaltBlocks.HOT,
                new HotAsphaltBlock(FabricAsphaltIds.block(AsphaltBlocks.HOT), () -> asphalt, () -> cracked));
        return List.of(registerItem(AsphaltBlocks.SMOOTH, asphalt),
                registerItem(AsphaltBlocks.CRACKED, cracked), registerItem(AsphaltBlocks.HOT, hot));
    }

    private static Block registerBlock(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(name), block);
    }

    private static Item registerItem(String name, Block block) {
        return Registry.register(BuiltInRegistries.ITEM, FabricBitumenPlatform.id(name),
                new BlockItem(block, FabricAsphaltIds.item(name)));
    }
}
