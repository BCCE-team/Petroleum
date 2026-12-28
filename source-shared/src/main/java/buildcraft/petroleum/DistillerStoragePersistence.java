package buildcraft.petroleum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
    @Override protected void loadAdditional(ValueInput tag){super.loadAdditional(tag);restore(tag.getStringOr("TankFluid","minecraft:empty"),tag.getIntOr("TankAmount",0),tag.getLongOr("StoredMj",0));restoreProgress(tag.getIntOr("BatchProgress",0));restoreCrackingMode(tag.getIntOr("CrackingMode",0));restoreCrackingBatch(tag.getStringOr("CrackingBatch",""));restoreProduct(tag.read("PolymerProduct",ItemStack.CODEC).orElse(ItemStack.EMPTY));}
    @Override protected void saveAdditional(ValueOutput tag){super.saveAdditional(tag);tag.putString("TankFluid",savedFluid());tag.putInt("TankAmount",savedAmount());tag.putLong("StoredMj",savedEnergy());tag.putInt("BatchProgress",savedProgress());tag.putInt("CrackingMode",savedCrackingMode());tag.putString("CrackingBatch",savedCrackingBatch());if(!savedProduct().isEmpty())tag.store("PolymerProduct",ItemStack.CODEC,savedProduct());}
}
