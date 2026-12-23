package buildcraft.petroleum;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

record BagPayload(BagSelectionRequest request) implements CustomPacketPayload {
    static final Type<BagPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Petroleum.ID, "bag_selection"));
    static final StreamCodec<RegistryFriendlyByteBuf, BagPayload> CODEC = StreamCodec.ofMember(
            (payload, buffer) -> payload.request.write(buffer), buffer -> new BagPayload(BagSelectionRequest.read(buffer)));

    @Override
    public Type<BagPayload> type() {
        return TYPE;
    }
}
