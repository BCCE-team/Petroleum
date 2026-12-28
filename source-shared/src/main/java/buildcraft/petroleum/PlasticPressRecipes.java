package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Stable recipe IDs: one per uncolored material/shape and one per synthetic bag tier.
 * A colored variant is chosen at runtime, never an independent recipe index. */
final class PlasticPressRecipes {
    private static final List<PlasticBlocks.Variant> BLOCKS;
    static {
        List<PlasticBlocks.Variant> rows=new ArrayList<>();
        for(var variant:PlasticBlocks.ALL)if(variant.color()==null)rows.add(variant);
        BLOCKS=List.copyOf(rows);
    }
    private PlasticPressRecipes(){}
    static int count(){return BLOCKS.size()+PetroleumBundle.Tier.values().length;}
    static boolean valid(int recipe){return recipe>=0&&recipe<count();}
    static boolean acceptsDye(int recipe){return recipe>=0&&recipe<BLOCKS.size();}
    static boolean isDye(ItemStack stack){return PlasticPressDyes.color(stack)!=null;}
    static boolean isAdditive(ItemStack stack){return !stack.isEmpty()&&stack.is(Items.OBSIDIAN);}
    /** Liquid-plastic cost per complete recipe batch, expressed in mB. */
    static int plasticCostMb(int recipe){
        if(!valid(recipe))return 0;
        if(acceptsDye(recipe))return 1000;
        return switch(PetroleumBundle.Tier.values()[recipe-BLOCKS.size()]){
            case BAG -> 350;
            case PACKED_BAG -> 1000;
            case SMALL_SACK -> 1500;
            case LARGE_SACK -> 1800;
            case OBSIDIAN_SACK -> 2000;
        };
    }
    static int obsidianCost(int recipe){
        if(!valid(recipe))return 0;
        if(acceptsDye(recipe))return BLOCKS.get(recipe).material()==PlasticBlocks.Material.OBSIDIAN?2:0;
        return PetroleumBundle.Tier.values()[recipe-BLOCKS.size()]==PetroleumBundle.Tier.OBSIDIAN_SACK?2:0;
    }
    static boolean requiresObsidian(int recipe){return obsidianCost(recipe)>0;}
    static boolean hasAdditive(int recipe,ItemStack stack){
        int cost=obsidianCost(recipe);
        return cost==0||isAdditive(stack)&&stack.getCount()>=cost;
    }
    private static int blockYield(PlasticBlocks.Variant variant){
        int base=switch(variant.material()){
            case LIGHTWEIGHT, TRANSPARENT, CORRUGATED -> 8;
            case PACKED -> 6;
            case OBSIDIAN -> 4;
        };
        return switch(variant.shape()){
            case BLOCK -> base;
            case SLAB -> base*2;
            case STAIRS -> base*3/2;
            case PANE -> base*5/2;
        };
    }
    static ItemStack stack(int recipe,ItemStack dye){
        if(!valid(recipe))return ItemStack.EMPTY;
        if(!acceptsDye(recipe)){
            var item=PetroleumBundle.Tier.values()[recipe-BLOCKS.size()].registeredItem();
            return item==null?ItemStack.EMPTY:new ItemStack(item);
        }
        DyeColor color=PlasticPressDyes.color(dye);
        var block=PlasticBlocks.recolor(BLOCKS.get(recipe),color);
        if(block==null)return ItemStack.EMPTY;
        ItemStack result=new ItemStack(block);
        result.setCount(blockYield(BLOCKS.get(recipe)));
        return result;
    }
}
