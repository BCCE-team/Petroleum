package buildcraft.petroleum;

import java.util.Arrays;
import java.util.List;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

final class FabricBundles {
    private FabricBundles() {}

    static List<Item> register() {
        return Arrays.stream(PetroleumBundle.Tier.values()).<Item>map(tier -> Registry.register(BuiltInRegistries.ITEM,
                FabricBitumenPlatform.id(tier.id), tier.create(FabricAsphaltIds.item(tier.id)))).toList();
    }
}
