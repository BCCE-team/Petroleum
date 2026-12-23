package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class NeoBagClientNetwork {
    static void send(BagSelectionRequest request) {
        if (Minecraft.getInstance().getConnection() != null) ClientPacketDistributor.sendToServer(new BagPayload(request));
    }
}
