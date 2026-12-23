package buildcraft.petroleum;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class ForgeBagNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Petroleum.ID, "bags"), () -> VERSION, VERSION::equals, VERSION::equals);

    static void register() {
        CHANNEL.registerMessage(0, BagSelectionRequest.class, BagSelectionRequest::write, BagSelectionRequest::read,
                (request, supplier) -> {
                    var context = supplier.get();
                    var player = context.getSender();
                    if (player != null) context.enqueueWork(() -> BagSelection.receive(player, request));
                    context.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void send(BagSelectionRequest request) {
        CHANNEL.sendToServer(request);
    }
}
