package buildcraft.petroleum;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
final class PlasticPressDyes {
    private PlasticPressDyes(){}
    static DyeColor color(ItemStack stack){
        return !stack.isEmpty()&&stack.getItem() instanceof DyeItem?stack.get(DataComponents.DYE):null;
    }
}
