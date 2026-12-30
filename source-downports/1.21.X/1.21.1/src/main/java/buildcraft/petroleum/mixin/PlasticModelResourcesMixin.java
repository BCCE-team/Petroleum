package buildcraft.petroleum.mixin;

import buildcraft.petroleum.PlasticRenderSettings;
import java.util.TreeMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.FallbackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Select optional model data without changing block states or other resource packs. */
@Mixin(FallbackResourceManager.class)
public abstract class PlasticModelResourcesMixin {
    @Unique private static final String petroleum$optionalDir = "petroleum_double_sided/";

    @Unique
    private static boolean petroleum$isPlasticModel(ResourceLocation id) {
        String path = id.getPath();
        return "buildcraftpetroleum".equals(id.getNamespace())
                && path.startsWith("models/block/") && path.contains("transparent_plastic")
                && path.endsWith(".json");
    }

    @Unique
    private static ResourceLocation petroleum$optionalId(ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), petroleum$optionalDir + id.getPath());
    }

    // ModelManager bulk loads the model directory. Some model loaders also
    // resolve an individual model; both routes must use the same startup mode.
    @Inject(method = {"getResource", "method_14486", "m_213713_"}, at = @At("RETURN"),
            cancellable = true, remap = false, require = 1)
    private void petroleum$selectPlasticModel(ResourceLocation id, CallbackInfoReturnable<Optional<Resource>> callback) {
        if (!petroleum$isPlasticModel(id) || !PlasticRenderSettings.doubleSided()) return;
        var original = callback.getReturnValue();
        if (original.isEmpty()) return;
        var manager = (FallbackResourceManager)(Object)this;
        var replacement = manager.getResource(petroleum$optionalId(id));
        // Do not replace a model overridden by a separate user resource pack.
        if (replacement.isPresent() && original.get().sourcePackId().equals(replacement.get().sourcePackId())) {
            callback.setReturnValue(replacement);
        }
    }

    @Inject(method = {"listResources", "method_14488", "m_214159_"}, at = @At("RETURN"),
            cancellable = true, remap = false, require = 1)
    private void petroleum$selectPlasticModels(String directory, Predicate<ResourceLocation> filter,
            CallbackInfoReturnable<Map<ResourceLocation, Resource>> callback) {
        if (!directory.equals("models") && !directory.equals("models/block")) return;
        var original = callback.getReturnValue();
        boolean containsPlastic = false;
        for (var id : original.keySet()) {
            if (petroleum$isPlasticModel(id)) { containsPlastic = true; break; }
        }
        if (!containsPlastic || !PlasticRenderSettings.doubleSided()) return;
        var manager = (FallbackResourceManager)(Object)this;
        // The companion assets live outside models/, so vanilla never loads
        // or bakes them separately when this setting is disabled.
        var optional = manager.listResources(petroleum$optionalDir + directory,
                id -> id.getPath().endsWith(".json"));
        Map<ResourceLocation, Resource> selected = new TreeMap<>(original);
        for (var entry : original.entrySet()) {
            var id = entry.getKey();
            if (!petroleum$isPlasticModel(id)) continue;
            var alternative = optional.get(petroleum$optionalId(id));
            if (alternative != null && entry.getValue().sourcePackId().equals(alternative.sourcePackId())) {
                selected.put(id, alternative);
            }
        }
        callback.setReturnValue(selected);
    }
}
