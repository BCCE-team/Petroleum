package net.minecraft.world.item;
public class ItemStack {
 public static final ItemStack EMPTY=new ItemStack(0);
 private int count;
 public ItemStack(int n){count=n;} public ItemStack copy(){return new ItemStack(count);}
 public int getCount(){return count;} public void setCount(int n){count=n;}
 public void shrink(int n){count-=n;} public boolean isEmpty(){return count<=0;}
}
