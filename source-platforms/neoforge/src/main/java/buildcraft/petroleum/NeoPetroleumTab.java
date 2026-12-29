package buildcraft.petroleum;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class NeoPetroleumTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Petroleum.ID);

    private NeoPetroleumTab() {}

    static void register(IEventBus bus, List<? extends Supplier<? extends Item>> asphaltItems) {
        TABS.register(CreativeTabInfo.ID, () -> CreativeModeTab.builder()
                .title(Component.translatable(CreativeTabInfo.TITLE))
                .icon(() -> new ItemStack(NeoBitumen.NORMAL.bucket.get()))
                .displayItems((parameters, output) -> {
                    output.accept(NeoBitumen.NORMAL.bucket.get());
                    output.accept(NeoBitumen.HOT.bucket.get());
                    output.accept(NeoBitumen.BOILING.bucket.get());
                    NeoFraction.FRACTIONS.values().forEach(fraction -> output.accept(fraction.bucket.get()));
                    output.accept(FuelPurifierContent.sulfur());
                    asphaltItems.forEach(item -> output.accept(item.get()));
                }).build());
        TABS.register(bus);
    }
}
