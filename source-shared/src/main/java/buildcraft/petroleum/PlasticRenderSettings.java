package buildcraft.petroleum;

import java.util.List;

import buildcraft.api.v2.BuildCraftApi;
import buildcraft.api.v2.BuildCraftServices;
import buildcraft.api.v2.config.ConfigDefinition;

/** Registered during common bootstrap; only client rendering consumes this restart-only value. */
public final class PlasticRenderSettings {
    static final String ID = Petroleum.ID + ":rendering/doubleSidedTransparentPlastic";
    private static volatile boolean enabled;

    private PlasticRenderSettings() {}

    static void register() {
        var definition = new ConfigDefinition(ID, ConfigDefinition.Section.CLIENT, List.of("Rendering"),
                ConfigDefinition.Scope.CLIENT, ConfigDefinition.Kind.BOOLEAN, "false", 0, 0, List.of(),
                "config.buildcraftpetroleum.double_sided_plastic.name",
                "config.buildcraftpetroleum.double_sided_plastic.description",
                "config.buildcraftpetroleum.double_sided_plastic.tooltip",
                "Double-sided transparent plastic",
                "Show the inner faces of transparent plastic in the world.",
                "May cause translucent sorting artifacts. Requires a client restart.",
                ConfigDefinition.ApplyPolicy.RESTART);
        // RESTART values are effective immediately at registration and remain fixed for the process.
        // Cache once, avoiding a synchronized configuration lookup for every rendered block face.
        enabled = Boolean.parseBoolean(BuildCraftApi.service(BuildCraftServices.CONFIGURATION).registerAddon(definition).get());
    }

    public static boolean doubleSided() {
        return enabled;
    }
}
