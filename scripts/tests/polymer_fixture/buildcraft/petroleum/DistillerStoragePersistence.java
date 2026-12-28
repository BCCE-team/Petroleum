package buildcraft.petroleum;
import net.minecraft.core.BlockPos;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.Level;import net.minecraft.world.level.block.entity.BlockEntityType;import net.minecraft.world.level.block.state.BlockState;
abstract class DistillerStoragePersistence {
 private final BlockState state;private final BlockPos pos;Level level;boolean removed;int dirty;
 DistillerStoragePersistence(BlockEntityType<?> type,BlockPos p,BlockState state){this.state=state;this.pos=p;}
 BlockPos getBlockPos(){return pos;}
 BlockState getBlockState(){return state;} Level getLevel(){return level;}
 boolean isRemoved(){return removed;} void setChanged(){dirty++;}
 abstract boolean pressController();abstract int savedPressRecipe();abstract ItemStack savedPressPreview();abstract void restorePressRecipe(int i,ItemStack s);
 abstract ItemStack savedProduct();abstract void restoreProduct(ItemStack stack);
 abstract String savedFluid();abstract int savedAmount();abstract long savedEnergy();
 abstract void restore(String id,int amount,long energy);abstract int savedProgress();abstract void restoreProgress(int ticks);
 abstract int savedCrackingMode();abstract void restoreCrackingMode(int id);
 abstract String savedCrackingBatch();abstract void restoreCrackingBatch(String feed);
}
