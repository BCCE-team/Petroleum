package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class DistillerHoldClientNetwork {
    static void send(DistillerHoldRequest request) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(new DistillerHoldPayload(request));
    }
}
