package buildcraft.petroleum;

import java.util.Objects;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgePetroleumTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Petroleum.ID);

    private ForgePetroleumTab() {}

    static void register(IEventBus bus) {
        TABS.register(CreativeTabInfo.ID, () -> CreativeModeTab.builder()
                .title(Component.translatable(CreativeTabInfo.TITLE))
                .icon(() -> new ItemStack(item(Bitumen.ID + "_bucket")))
                .displayItems((parameters, output) -> {
                    output.accept(item(Bitumen.ID + "_bucket"));
                    output.accept(item(Bitumen.HOT_ID + "_bucket"));
                    output.accept(item(Bitumen.BOILING_ID + "_bucket"));
                    for (PetroleumFraction fraction : PetroleumFraction.values()) output.accept(item(fraction.id + "_bucket"));
                    output.accept(FuelPurifierContent.sulfur());
                    output.accept(item(AsphaltBlocks.SMOOTH));
                    AsphaltBlocks.CRACKED_VARIANTS.forEach(name -> output.accept(item(name)));
                    output.accept(item(AsphaltBlocks.HOT));
                    PlasticBlocks.ALL.forEach(variant -> output.accept(item(variant.id())));
                    for (var tier : PetroleumBundle.Tier.values()) output.accept(item(tier.id));
                }).build());
        TABS.register(bus);
    }

    private static Item item(String name) {
        var id = new ResourceLocation(Petroleum.ID, name);
        return Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(id), id::toString);
    }

    static Item.Properties itemProperties(Item.Properties properties) {
        return properties;
    }
}
