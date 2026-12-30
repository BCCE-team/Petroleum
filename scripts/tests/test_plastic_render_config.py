"""Test the startup setting, direct and bulk model-resource selection in both modes."""
import os
from pathlib import Path
import re
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]


class PlasticRenderConfig(unittest.TestCase):
    def test_default_and_optional_assets(self):
        config = ROOT / "source-shared/src/main/java/buildcraft/petroleum/PlasticRenderSettings.java"
        mixin = ROOT / "source-families/old/src/main/java/buildcraft/petroleum/mixin/PlasticModelResourcesMixin.java"
        source = mixin.read_text()
        # Run the actual callback bodies against an isolated resource-manager fixture.
        body = source.split("public abstract class PlasticModelResourcesMixin {", 1)[1].rsplit("}", 1)[0]
        body = re.sub(r'@Inject\(.*?require = 1\)\s*', '', body, flags=re.S).replace("@Unique ", "").replace("@Unique\n", "")
        code = """package buildcraft.petroleum;
import java.util.*;
import java.util.function.Predicate;
import buildcraft.api.v2.BuildCraftApi;
import buildcraft.api.v2.config.ConfigDefinition;
class Probe extends FallbackResourceManager {
 @BODY@
 public Optional<Resource> getResource(ResourceLocation id) {
  var ci=new CallbackInfoReturnable<Optional<Resource>>(super.getResource(id));
  petroleum$selectPlasticModel(id,ci);return ci.getReturnValue();
 }
 public Map<ResourceLocation,Resource> listResources(String dir,Predicate<ResourceLocation> filter) {
  var ci=new CallbackInfoReturnable<Map<ResourceLocation,Resource>>(super.listResources(dir,filter));
  petroleum$selectPlasticModels(dir,filter,ci);return ci.getReturnValue();
 }
 static ResourceLocation id(String path){return new ResourceLocation("buildcraftpetroleum",path);}
 static void ok(boolean b,String why){if(!b)throw new AssertionError(why);}
 public static void main(String[] args)throws Exception{
   boolean enabled=Boolean.parseBoolean(args[0]);
   ok(!PlasticRenderSettings.doubleSided(),"safe before bootstrap");
   BuildCraftApi.saved=Boolean.toString(enabled);
   PlasticRenderSettings.register();
   ok(PlasticRenderSettings.doubleSided()==enabled,"startup default/toggle");
   var def=BuildCraftApi.definition;
   ok(def.id().equals("buildcraftpetroleum:rendering/doubleSidedTransparentPlastic"),"addon namespace");
   ok(def.section()==ConfigDefinition.Section.CLIENT && def.scope()==ConfigDefinition.Scope.CLIENT,"client only");
   ok(def.kind()==ConfigDefinition.Kind.BOOLEAN && def.defaultValue().equals("false"),"disabled by default");
   ok(def.applyPolicy()==ConfigDefinition.ApplyPolicy.RESTART,"restart only");
   ok(def.category().equals(List.of("Rendering")),"rendering category");
   var p=new Probe();
   var model=id("models/block/magenta_transparent_plastic_joined_north_0.json");
   var alt=id("petroleum_double_sided/"+model.getPath());
   var pane=id("models/block/corrugated_transparent_plastic_pane_post_0.json");
   var paneAlt=id("petroleum_double_sided/"+pane.getPath());
   var opaque=id("models/block/packed_plastic.json");
   var other=new ResourceLocation("minecraft","models/block/transparent_plastic.json");
   p.resources.put(model,new Resource("mod","normal"));p.resources.put(alt,new Resource("mod","enhanced"));
   p.resources.put(pane,new Resource("user","custom"));p.resources.put(paneAlt,new Resource("mod","should not replace"));
   p.resources.put(opaque,new Resource("mod","opaque"));p.resources.put(other,new Resource("other","other"));
   p.resources.put(id("petroleum_double_sided/models/block/packed_plastic.json"),new Resource("mod","bad"));
   ok(p.getResource(model).orElseThrow().data().equals(enabled?"enhanced":"normal"),"direct selection");
   var list=p.listResources("models",x->x.getPath().endsWith(".json"));
   ok(list.size()==4,"no duplicate baked resources");
   ok(list.get(model).data().equals(enabled?"enhanced":"normal"),"bulk selection");
   ok(list.get(pane).data().equals("custom")&&p.getResource(pane).orElseThrow().data().equals("custom"),"resource pack overrides");
   ok(list.get(opaque).data().equals("opaque")&&list.get(other).data().equals("other"),"unrelated models unchanged");
   ok(p.listResources("models/block",x->x.getPath().contains("magenta")).size()==1,"filter preserved");
   p.resources.remove(alt);
   ok(p.getResource(model).orElseThrow().data().equals("normal"),"missing companion falls back");
   ok(p.listResources("models",x->true).get(model).data().equals("normal"),"bulk missing companion falls back");
   BuildCraftApi.saved=Boolean.toString(!enabled);
   ok(PlasticRenderSettings.doubleSided()==enabled,"change requires restart");
   System.out.println("PLASTIC_RENDER_CONFIG_PASS "+enabled);
 }
}
record ResourceLocation(String namespace,String path) implements Comparable<ResourceLocation>{
 String getNamespace(){return namespace;} String getPath(){return path;}
 public int compareTo(ResourceLocation other){int v=namespace.compareTo(other.namespace);return v==0?path.compareTo(other.path):v;}
}
record Resource(String sourcePackId,String data){}
class FallbackResourceManager {
 Map<ResourceLocation,Resource> resources=new TreeMap<>();
 public Optional<Resource> getResource(ResourceLocation id){return Optional.ofNullable(resources.get(id));}
 public Map<ResourceLocation,Resource> listResources(String dir,Predicate<ResourceLocation> f){
  Map<ResourceLocation,Resource> result=new TreeMap<>();resources.forEach((id,r)->{if(id.getPath().startsWith(dir+"/")&&f.test(id))result.put(id,r);});return result;
 }
}
class CallbackInfoReturnable<T> {
 T value; CallbackInfoReturnable(T v){value=v;} T getReturnValue(){return value;} void setReturnValue(T v){value=v;}
}
""".replace("@BODY@", body)
        ecj = os.getenv("BCP_TEST_ECJ")
        compiler = ["java", "-jar", ecj, "-17", "-proc:none"] if ecj else ["java", "-m", "jdk.compiler/com.sun.tools.javac.Main"]
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            stubs = {
                "BuildCraftApi.java": """package buildcraft.api.v2;
import buildcraft.api.v2.config.ConfigDefinition;
public final class BuildCraftApi {
 public static String saved;
 public static ConfigDefinition definition;
 public static BuildCraftApi service(Object key){return new BuildCraftApi();}
 public java.util.function.Supplier<String> registerAddon(ConfigDefinition def){
  if(definition!=null)throw new AssertionError("duplicate");
  definition=def;return () -> saved;
 }
}""",
                "BuildCraftServices.java": """package buildcraft.api.v2;
public final class BuildCraftServices {public static final Object CONFIGURATION=new Object();}""",
                "ConfigDefinition.java": """package buildcraft.api.v2.config;
public record ConfigDefinition(String id, Section section, java.util.List<String> category, Scope scope,
 Kind kind, String defaultValue, double minimum, double maximum, java.util.List<String> choices,
 String nameKey, String descriptionKey, String tooltipKey, String fallbackName,
 String fallbackDescription, String fallbackTooltip, ApplyPolicy applyPolicy){
 public enum Section{CLIENT,WORLD,BALANCE}
 public enum Scope{CLIENT,SERVER}
 public enum Kind{BOOLEAN}
 public enum ApplyPolicy{RESTART,WORLD_RESTART,LIVE}
}""",
                "Petroleum.java": """package buildcraft.petroleum;
public final class Petroleum {public static final String ID="buildcraftpetroleum";}"""
            }
            for name, content in stubs.items():
                (root / name).write_text(content)
            probe = root / "Probe.java"
            probe.write_text(code)
            subprocess.run(compiler + ["-d", tmp, str(config), str(probe)] +
                           [str(root / name) for name in stubs], check=True)
            for mode in ("false", "true"):
                game = root / mode
                subprocess.run(["java", "-Dtest.game.dir="+str(game), "-cp", tmp, "buildcraft.petroleum.Probe", mode, str(game)], check=True)


if __name__ == "__main__":
    unittest.main()
