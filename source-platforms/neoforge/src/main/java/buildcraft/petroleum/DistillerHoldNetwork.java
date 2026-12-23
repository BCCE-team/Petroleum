package buildcraft.petroleum;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.HandlerThread;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class DistillerHoldNetwork {
    static void registerTicks() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> DistillerHoldServer.tick(event.getServer()));
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").executesOn(HandlerThread.MAIN).playToServer(DistillerHoldPayload.TYPE, DistillerHoldPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) DistillerHoldServer.receive(player, payload.request());
        });
    }
}
