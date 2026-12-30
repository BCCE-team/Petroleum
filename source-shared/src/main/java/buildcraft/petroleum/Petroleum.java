package buildcraft.petroleum;

import java.util.logging.Logger;

/** Shared entry point; keep loader-specific APIs in source-platforms. */
public final class Petroleum {
    public static final String ID = "buildcraftpetroleum";
    private static final Logger LOGGER = Logger.getLogger(ID);

    private Petroleum() {}

    public static void initialize() {
        PlasticRenderSettings.register();
        PlasticPaintRegistration.register();
        PetroleumFuelProfiles.register();
        LOGGER.info("BuildCraft Petroleum initialized");
    }
}
