package buildcraft.petroleum;

import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoPurifierItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);
    private NeoPurifierItems() {}
    static void register(IEventBus bus) {
        var sulfur = ITEMS.registerItem(FuelPurifierContent.SULFUR_ID, Item::new);
        FuelPurifierContent.bindSulfur(sulfur);
        ITEMS.register(bus);
    }
}
