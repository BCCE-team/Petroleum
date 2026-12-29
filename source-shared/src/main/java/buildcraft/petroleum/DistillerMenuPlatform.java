package buildcraft.petroleum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import java.util.function.Predicate;
final class DistillerMenuPlatform {
    static Level level(Player player){return player.level();}
    static Slot slot(Inventory inv,int index,int x,int y,boolean hotbar){return new Slot(inv,index,x,y);}
    static Slot pressSlot(Container container,int index,int x,int y,Predicate<ItemStack> accepts){
        return new Slot(container,index,x,y){
            @Override public boolean mayPlace(ItemStack stack){return accepts.test(stack);}
        };
    }
    static Slot outputSlot(Container container,int index,int x,int y){
        return new Slot(container,index,x,y){
            @Override public boolean mayPlace(ItemStack stack){return false;}
            @Override public boolean mayPickup(Player player){return container.stillValid(player);}
        };
    }
}
