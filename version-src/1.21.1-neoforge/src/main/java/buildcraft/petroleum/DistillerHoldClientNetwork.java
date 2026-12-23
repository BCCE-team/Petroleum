package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

final class DistillerHoldClientNetwork {
    static void send(DistillerHoldRequest request) {
        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new DistillerHoldPayload(request));
    }
}
