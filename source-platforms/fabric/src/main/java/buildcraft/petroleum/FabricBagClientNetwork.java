package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class FabricBagClientNetwork {
    static void send(BagSelectionRequest request) {
        if (ClientPlayNetworking.canSend(BagPayload.TYPE)) ClientPlayNetworking.send(new BagPayload(request));
    }
}
