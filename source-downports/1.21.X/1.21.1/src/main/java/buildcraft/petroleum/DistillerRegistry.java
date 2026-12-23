package buildcraft.petroleum;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
final class DistillerRegistry {
    private DistillerRegistry(){}
    static String name(Fluid f){return BuiltInRegistries.FLUID.getKey(f).toString();}
    static Fluid fluid(String id){var key=ResourceLocation.tryParse(id);return key==null?Fluids.EMPTY:BuiltInRegistries.FLUID.get(key);}
    static int id(Fluid f){return BuiltInRegistries.FLUID.getId(f);}
    static Fluid byId(int id){Fluid f=BuiltInRegistries.FLUID.byId(id);return f==null?Fluids.EMPTY:f;}
    static boolean isOil(Fluid f){String id=name(f);return id.equals("buildcraftenergy:oil") || id.equals("buildcraftenergy:oil_heat_1") || id.equals("buildcraftenergy:oil_heat_2");}
    static Item bucket(Fluid f){return f.getBucket();}
    static Fluid oilFromBucket(Item item){for(String id:new String[]{"buildcraftenergy:oil","buildcraftenergy:oil_heat_1","buildcraftenergy:oil_heat_2"}){
        Fluid f=fluid(id);if(f!=Fluids.EMPTY && bucket(f)==item)return f;}return Fluids.EMPTY;}
}
