package buildcraft.petroleum;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

final class FabricPurifierItems {
    private FabricPurifierItems() {}
    static void register() {
        String id = FuelPurifierContent.SULFUR_ID;
        Item sulfur = Registry.register(BuiltInRegistries.ITEM, FabricBitumenPlatform.id(id),
                new Item(FabricAsphaltIds.item(id)));
        FuelPurifierContent.bindSulfur(() -> sulfur);
    }
}
