package buildcraft.petroleum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
abstract class DistillerStoragePersistence extends BlockEntity {
    DistillerStoragePersistence(BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    private boolean pressCopperAssembly;
    abstract boolean pressController();
    final boolean pressCopperAssembly(){return pressController()&&pressCopperAssembly;}
    final void markPressCopperAssembly(){if(pressController()){pressCopperAssembly=true;setChanged();}}
    abstract int savedPressRecipe();
    abstract ItemStack savedPressPreview();
    abstract void restorePressRecipe(int index,ItemStack preview);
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
    @Override protected void loadAdditional(ValueInput tag){super.loadAdditional(tag);pressCopperAssembly=tag.getIntOr("PressCopperAssembly",0)==1;restore(tag.getStringOr("TankFluid","minecraft:empty"),tag.getIntOr("TankAmount",0),tag.getLongOr("StoredMj",0));restoreProgress(tag.getIntOr("BatchProgress",0));restoreCrackingMode(tag.getIntOr("CrackingMode",0));restoreCrackingBatch(tag.getStringOr("CrackingBatch",""));restoreProduct(tag.read("PolymerProduct",ItemStack.CODEC).orElse(ItemStack.EMPTY));restorePressRecipe(tag.getIntOr("PressRecipe",-1),tag.read("PressPreview",ItemStack.CODEC).orElse(ItemStack.EMPTY));}
    @Override protected void saveAdditional(ValueOutput tag){super.saveAdditional(tag);tag.putString("TankFluid",savedFluid());tag.putInt("TankAmount",savedAmount());tag.putLong("StoredMj",savedEnergy());tag.putInt("BatchProgress",savedProgress());tag.putInt("CrackingMode",savedCrackingMode());tag.putString("CrackingBatch",savedCrackingBatch());if(!savedProduct().isEmpty())tag.store("PolymerProduct",ItemStack.CODEC,savedProduct());if(pressController()){if(pressCopperAssembly)tag.putInt("PressCopperAssembly",1);tag.putInt("PressRecipe",savedPressRecipe());if(!savedPressPreview().isEmpty())tag.store("PressPreview",ItemStack.CODEC,savedPressPreview());}}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){
        return pressController()?saveWithoutMetadata(lookup):super.getUpdateTag(lookup);
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return pressController()?ClientboundBlockEntityDataPacket.create(this):null;}
}
