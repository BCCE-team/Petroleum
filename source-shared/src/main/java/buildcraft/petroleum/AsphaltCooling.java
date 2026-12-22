package buildcraft.petroleum;

/** Cooldown is split into steps so changes in weather apply to asphalt already placed. */
final class AsphaltCooling {
    static final int STEPS = 15;
    private static final int BASE_STEP_TICKS = 90 * 20 / STEPS;

    private AsphaltCooling() {}

    // Approximate the local air temperature using the biome and a lapse rate above sea level.
    static float airTemperature(float biomeTemperature, int height, int seaLevel) {
        return biomeTemperature - 0.00125F * Math.max(0, height - seaLevel - 17);
    }

    static int stepTicks(float temperature, boolean raining) {
        double factor = Math.max(0.5, Math.min(2.0, 1.0 + 0.6 * (temperature - 0.8)));
        int dryTicks = 2 * (int) Math.round(BASE_STEP_TICKS / 2.0 * factor);
        return raining ? dryTicks / 2 : dryTicks;
    }

    static float crackChance(boolean water, boolean rainExposed) {
        return water ? 0.30F : rainExposed ? 0.05F : 0F;
    }
}
