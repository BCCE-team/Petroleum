package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.PacketDistributor;

final class NeoBagClientNetwork {
    static void send(BagSelectionRequest request) {
        if (Minecraft.getInstance().getConnection() != null) PacketDistributor.sendToServer(new BagPayload(request));
    }
}
