package buildcraft.petroleum;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
final class PlasticPressDyes {
    private PlasticPressDyes(){}
    static DyeColor color(ItemStack stack){
        return !stack.isEmpty()&&stack.getItem() instanceof DyeItem dye?dye.getDyeColor():null;
    }
}
