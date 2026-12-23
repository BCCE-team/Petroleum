package buildcraft.petroleum;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
final class DistillerMenuPlatform {
    static Level level(Player player){return player.level();}
    static Slot slot(Inventory inv,int index,int x,int y,boolean hotbar){return new Slot(inv,index,x,y,hotbar?Slot.Section.HOTBAR:Slot.Section.INVENTORY);}
}
