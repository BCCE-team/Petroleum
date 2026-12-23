package buildcraft.petroleum;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

final class FabricBagNetwork {
    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(BagPayload.TYPE, BagPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(BagPayload.TYPE,
                (payload, context) -> BagSelection.receive(context.player(), payload.request()));
    }
}
