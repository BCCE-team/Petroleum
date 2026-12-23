package buildcraft.petroleum;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

final class FabricBagContents {
    static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, BagPayload.TYPE.id().withPath("bag_contents"), BagContents.TYPE);
    }
}
