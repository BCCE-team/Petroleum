package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

final class FabricBagClientNetwork {
    static void send(BagSelectionRequest request) {
        if (!ClientPlayNetworking.canSend(FabricBagNetwork.ID)) return;
        var buffer = PacketByteBufs.create();
        request.write(buffer);
        ClientPlayNetworking.send(FabricBagNetwork.ID, buffer);
    }
}
