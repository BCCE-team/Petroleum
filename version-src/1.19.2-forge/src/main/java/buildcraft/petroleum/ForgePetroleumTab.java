package buildcraft.petroleum;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;

final class ForgePetroleumTab {
    // In 1.19.2 the constructor registers the tab, and items select it in their properties.
    private static final CreativeModeTab TAB = new CreativeModeTab(Petroleum.ID + "." + CreativeTabInfo.ID) {
        @Override
        public ItemStack makeIcon() {
            return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(Petroleum.ID, Bitumen.ID + "_bucket")));
        }
    };

    private ForgePetroleumTab() {}

    // Called at mod startup, before item properties need the tab.
    static void register(IEventBus bus) {}

    static Item.Properties itemProperties(Item.Properties properties) {
        return properties.tab(TAB);
    }
}
