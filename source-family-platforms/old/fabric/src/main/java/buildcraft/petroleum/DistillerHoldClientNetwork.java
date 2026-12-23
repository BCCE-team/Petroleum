package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;

final class DistillerHoldClientNetwork {
    static void send(DistillerHoldRequest request) {
        if (!ClientPlayNetworking.canSend(DistillerHoldNetwork.ID)) return;
        var buffer = PacketByteBufs.create();
        request.write(buffer);
        ClientPlayNetworking.send(DistillerHoldNetwork.ID, buffer);
    }
}
