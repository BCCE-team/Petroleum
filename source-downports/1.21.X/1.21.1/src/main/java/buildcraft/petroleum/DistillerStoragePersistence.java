package buildcraft.petroleum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
abstract class DistillerStoragePersistence extends BlockEntity {
    DistillerStoragePersistence(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    abstract ItemStack savedProduct();
    abstract void restoreProduct(ItemStack stack);
    abstract String savedFluid();
    abstract int savedAmount();
    abstract long savedEnergy();
    abstract void restore(String id,int amount,long energy);
    abstract int savedProgress();
    abstract void restoreProgress(int ticks);
    abstract int savedCrackingMode();
    abstract void restoreCrackingMode(int id);
    abstract String savedCrackingBatch();
    abstract void restoreCrackingBatch(String feed);
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.loadAdditional(tag,lookup);restore(tag.getString("TankFluid"),tag.getInt("TankAmount"),tag.getLong("StoredMj"));restoreProgress(tag.getInt("BatchProgress"));restoreCrackingMode(tag.getInt("CrackingMode"));restoreCrackingBatch(tag.getString("CrackingBatch"));restoreProduct(ItemStack.parseOptional(lookup,tag.getCompound("PolymerProduct")));}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);tag.putString("TankFluid",savedFluid());tag.putInt("TankAmount",savedAmount());tag.putLong("StoredMj",savedEnergy());tag.putInt("BatchProgress",savedProgress());tag.putInt("CrackingMode",savedCrackingMode());tag.putString("CrackingBatch",savedCrackingBatch());if(!savedProduct().isEmpty())tag.put("PolymerProduct",savedProduct().save(lookup));}
}
