package buildcraft.petroleum;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

record DistillerHoldPayload(DistillerHoldRequest request) implements CustomPacketPayload {
    static final Type<DistillerHoldPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Petroleum.ID, "distiller_hold"));
    static final StreamCodec<RegistryFriendlyByteBuf, DistillerHoldPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> payload.request.write(buffer), buffer -> new DistillerHoldPayload(DistillerHoldRequest.read(buffer)));

    @Override
    public Type<DistillerHoldPayload> type() {
        return TYPE;
    }
}
