package buildcraft.petroleum;

import net.minecraft.network.FriendlyByteBuf;

/** A heartbeat/explicit cancel; no client-supplied progress, duration, or origin is trusted. */
public record DistillerHoldRequest(boolean holding, long packedPos, byte hand, byte face) {
    public static DistillerHoldRequest read(FriendlyByteBuf buffer) {
        return new DistillerHoldRequest(buffer.readBoolean(), buffer.readLong(), buffer.readByte(), buffer.readByte());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeBoolean(holding);
        buffer.writeLong(packedPos);
        buffer.writeByte(hand);
        buffer.writeByte(face);
    }
}
