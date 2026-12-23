package buildcraft.petroleum;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;

final class FabricBagNetwork {
    static final ResourceLocation ID = new ResourceLocation(Petroleum.ID, "bag_selection");

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buffer, sender) -> {
            var request = BagSelectionRequest.read(buffer);
            server.execute(() -> BagSelection.receive(player, request));
        });
    }
}
