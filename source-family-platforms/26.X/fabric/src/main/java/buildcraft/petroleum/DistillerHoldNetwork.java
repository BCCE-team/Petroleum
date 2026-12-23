package buildcraft.petroleum;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

final class DistillerHoldNetwork {
    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(DistillerHoldServer::tick);
        PayloadTypeRegistry.serverboundPlay().register(DistillerHoldPayload.TYPE, DistillerHoldPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DistillerHoldPayload.TYPE,
                (payload, context) -> {
                    var player = context.player();
                    context.server().execute(() -> DistillerHoldServer.receive(player, payload.request()));
                });
    }
}
