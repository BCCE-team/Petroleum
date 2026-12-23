package buildcraft.petroleum;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgeBundles {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);

    private ForgeBundles() {}

    static void register(IEventBus bus) {
        for (var tier : PetroleumBundle.Tier.values()) {
            ITEMS.register(tier.id, () -> tier.create(ForgePetroleumTab.itemProperties(new Item.Properties())));
        }
        ITEMS.register(bus);
    }
}
