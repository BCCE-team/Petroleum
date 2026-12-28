package net.minecraft.world.item;
import net.minecraft.world.level.block.Block;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(0);
 private static final Item STUB=new Item();
 private final Item item;private int count;
 public ItemStack(int n){this(STUB,n);} public ItemStack(Item item){this(item,1);}
 public ItemStack(Block block){this(block.asItem());}
 public ItemStack(Item item,int n){this.item=item;count=n;}
 public ItemStack copy(){return new ItemStack(item,count);}
 public Item getItem(){return item;} public boolean is(Item i){return item==i;}
 public int getMaxStackSize(){return item.maxSize;}
 public int getCount(){return count;} public void setCount(int n){count=n;}
 public void shrink(int n){count-=n;} public void grow(int n){count+=n;} public boolean isEmpty(){return count<=0;}
}
