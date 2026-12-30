package buildcraft.petroleum;
import java.util.*;import net.minecraft.world.level.material.*;import net.minecraft.world.item.Item;
final class DistillerRegistry {
 static final Map<String,Fluid> FLUIDS=new HashMap<>();
 static {FLUIDS.put("buildcraftenergy:oil_residue_heat_1",new Fluid("buildcraftenergy:oil_residue_heat_1"));for(var f:PetroleumFraction.values())FLUIDS.put(Petroleum.ID+":"+f.id,new Fluid(Petroleum.ID+":"+f.id));}
 static String name(Fluid f){return f.id;}
 static Fluid fluid(String id){return FLUIDS.getOrDefault(id,Fluids.EMPTY);}
 static Item bucket(Fluid f){return f.bucket;}
 static boolean isOil(Fluid f){return f.id.equals("buildcraftenergy:oil");}
}
