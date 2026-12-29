package buildcraft.petroleum;

import java.util.List;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class FabricPetroleumTab {
    private FabricPetroleumTab() {}

    static void register(List<Item> asphaltItems) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, FabricBitumenPlatform.id(CreativeTabInfo.ID),
                FabricCreativeModeTab.builder()
                        .title(Component.translatable(CreativeTabInfo.TITLE))
                        .icon(() -> new ItemStack(FabricBitumen.NORMAL.bucket))
                        .displayItems((parameters, output) -> {
                            output.accept(FabricBitumen.NORMAL.bucket);
                            output.accept(FabricBitumen.HOT.bucket);
                            output.accept(FabricBitumen.BOILING.bucket);
                            FabricFraction.FRACTIONS.values().forEach(fraction -> output.accept(fraction.bucket));
                            output.accept(FuelPurifierContent.sulfur());
                            asphaltItems.forEach(output::accept);
                        }).build());
    }
}
