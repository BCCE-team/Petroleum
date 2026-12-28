package buildcraft.petroleum;
import java.util.*;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
final class PlasticBlocks {
 enum Material{TRANSPARENT,CORRUGATED,LIGHTWEIGHT,PACKED,OBSIDIAN}
 enum Shape{BLOCK,SLAB,STAIRS,PANE}
 record Variant(Material material,Shape shape,DyeColor color){}
 static final List<Variant> ALL=new ArrayList<>();
 static final Map<Variant,Block> BLOCKS=new HashMap<>();
 static {
  for(Material m:Material.values())for(Shape s:Shape.values()){
   if(s==Shape.PANE&&m!=Material.TRANSPARENT&&m!=Material.CORRUGATED)continue;
   register(new Variant(m,s,null));
   for(DyeColor color:DyeColor.values())register(new Variant(m,s,color));
  }
 }
 static void register(Variant v){ALL.add(v);BLOCKS.put(v,new Block());}
 static Block recolor(Variant v,DyeColor c){return BLOCKS.get(new Variant(v.material(),v.shape(),c));}
}
