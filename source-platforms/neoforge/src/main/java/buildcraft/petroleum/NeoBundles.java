package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoBundles {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    private NeoBundles() {}

    static void registerContents(IEventBus bus) {
        COMPONENTS.register("bag_contents", () -> BagContents.TYPE);
        COMPONENTS.register(bus);
    }

    static List<Supplier<? extends Item>> register(IEventBus bus) {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        for (var tier : PetroleumBundle.Tier.values()) items.add(ITEMS.registerItem(tier.id, tier::create));
        ITEMS.register(bus);
        return List.copyOf(items);
    }
}
