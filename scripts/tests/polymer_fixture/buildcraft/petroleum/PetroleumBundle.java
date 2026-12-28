package buildcraft.petroleum;
import net.minecraft.world.item.Item;
final class PetroleumBundle {
 enum Tier {BAG,PACKED_BAG,SMALL_SACK,LARGE_SACK,OBSIDIAN_SACK;
  private final Item item=new Item(1);
  Item registeredItem(){return item;}
 }
}
