package buildcraft.petroleum;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;

final class DistillerHoldNetwork {
    static final ResourceLocation ID = new ResourceLocation(Petroleum.ID, "distiller_hold");

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DistillerHoldServer::tick);
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buffer, sender) -> {
            var request = DistillerHoldRequest.read(buffer);
            server.execute(() -> DistillerHoldServer.receive(player, request));
        });
    }
}
