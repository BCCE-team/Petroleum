package buildcraft.petroleum;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

/** Native sided input or extraction-only output. Transactions restore the full product stack on rollback. */
final class PolymerizerNativeOutput extends SnapshotParticipant<ItemStack> implements SingleSlotStorage<ItemVariant> {
    private final AtmosphericDistillerPortEntity port;
    PolymerizerNativeOutput(AtmosphericDistillerPortEntity port){this.port=port;}
    protected ItemStack createSnapshot(){return port.productStack();}
    protected void readSnapshot(ItemStack snapshot){port.replaceProduct(snapshot,false);}
    protected void onFinalCommit(){port.setChanged();}
    public ItemVariant getResource(){return ItemVariant.of(port.productStack());}
    public boolean isResourceBlank(){return port.productStack().isEmpty();}
    public long getAmount(){return port.productStack().getCount();}
    public long getCapacity(){ItemStack current=port.productStack();return current.isEmpty()?64:current.getMaxStackSize();}
    public boolean supportsInsertion(){return port.itemInputPort()&&!port.isRemoved();}
    public boolean supportsExtraction(){return port.productPort()&&!port.isRemoved();}
    public long insert(ItemVariant resource,long count,TransactionContext tx){
        if(!supportsInsertion()||count<=0||resource.isBlank())return 0;
        int n=(int)Math.min(count,resource.toStack().getMaxStackSize());
        ItemStack offered=resource.toStack(n);
        int accepted=n-port.insertProduct(offered,false).getCount();
        if(accepted<=0)return 0;
        updateSnapshots(tx);
        port.replaceProduct(resource.toStack(port.productStack().getCount()+accepted),false);
        return accepted;
    }
    public long extract(ItemVariant resource,long count,TransactionContext tx){
        if(!supportsExtraction()||count<=0||resource.isBlank()||!resource.equals(getResource()))return 0;
        ItemStack result=port.extractProduct((int)Math.min(count,64),false);
        if(result.isEmpty())return 0;
        updateSnapshots(tx);
        ItemStack rest=port.productStack();rest.shrink(result.getCount());port.replaceProduct(rest,false);
        return result.getCount();
    }
}
