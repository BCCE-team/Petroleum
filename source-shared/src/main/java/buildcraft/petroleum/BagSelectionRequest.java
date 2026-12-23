package buildcraft.petroleum;

import net.minecraft.network.FriendlyByteBuf;

record BagSelectionRequest(int menuId, int slot, int index) {
    static BagSelectionRequest read(FriendlyByteBuf buffer) {
        return new BagSelectionRequest(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(menuId);
        buffer.writeVarInt(slot);
        buffer.writeVarInt(index);
    }
}
