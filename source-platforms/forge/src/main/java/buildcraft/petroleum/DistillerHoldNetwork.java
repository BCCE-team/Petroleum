package buildcraft.petroleum;

import java.util.Optional;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

final class DistillerHoldNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Petroleum.ID, "distiller_hold"), () -> VERSION, VERSION::equals, VERSION::equals);

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) DistillerHoldServer.tick(event.getServer());
        });
        CHANNEL.registerMessage(0, DistillerHoldRequest.class, DistillerHoldRequest::write, DistillerHoldRequest::read,
                (request, supplier) -> {
                    var context = supplier.get();
                    var player = context.getSender();
                    if (player != null) context.enqueueWork(() -> DistillerHoldServer.receive(player, request));
                    context.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void send(DistillerHoldRequest request) {
        CHANNEL.sendToServer(request);
    }
}
