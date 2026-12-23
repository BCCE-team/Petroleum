package buildcraft.petroleum;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class NeoBagNetwork {
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(BagPayload.TYPE, BagPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) BagSelection.receive(player, payload.request());
        });
    }
}
