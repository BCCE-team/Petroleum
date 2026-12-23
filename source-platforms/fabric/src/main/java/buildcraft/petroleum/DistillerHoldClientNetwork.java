package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

final class DistillerHoldClientNetwork {
    static void send(DistillerHoldRequest request) {
        if (ClientPlayNetworking.canSend(DistillerHoldPayload.TYPE)) ClientPlayNetworking.send(new DistillerHoldPayload(request));
    }
}
