package buildcraft.petroleum;
import buildcraft.lib.platform.storage.ItemStorage;
import net.minecraft.world.item.ItemStack;

/** Shared slot view used by the legacy Forge and NeoForge native adapters. */
final class PolymerizerOutput implements ItemStorage {
    private final AtmosphericDistillerPortEntity port;
    PolymerizerOutput(AtmosphericDistillerPortEntity port){this.port=port;}
    public int getSlots(){return 1;}
    public ItemStack getStackInSlot(int slot){return slot==0?port.productStack():ItemStack.EMPTY;}
    public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return stack;}
    public ItemStack extractItem(int slot,int amount,boolean simulate){return slot==0?port.extractProduct(amount,!simulate):ItemStack.EMPTY;}
    public int getSlotLimit(int slot){return slot==0?64:0;}
    public boolean isItemValid(int slot,ItemStack stack){return false;}
}
