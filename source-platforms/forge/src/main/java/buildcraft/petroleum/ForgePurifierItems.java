package buildcraft.petroleum;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgePurifierItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);
    private ForgePurifierItems() {}
    static void register(IEventBus bus) {
        var sulfur = ITEMS.register(FuelPurifierContent.SULFUR_ID,
                () -> new Item(ForgePetroleumTab.itemProperties(new Item.Properties())));
        FuelPurifierContent.bindSulfur(sulfur);
        ITEMS.register(bus);
    }
}
