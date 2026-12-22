package buildcraft.petroleum;

/** Immersion palette, kept independent of the fluid's surface sprite tint. */
public final class BitumenFog {
    public static final float END = 3.0F;

    private BitumenFog() {}

    public static int color(int temperature) {
        // Like BCCE oil: midpoint of the dark and light tones, then +16 per heat stage.
        if (temperature == Bitumen.BOILING_TEMPERATURE) return 0x4A4A4A;
        if (temperature == Bitumen.HOT_TEMPERATURE) return 0x3A3A3A;
        return 0x2A2A2A;
    }

    public static float channel(int color, int shift) {
        return ((color >>> shift) & 0xFF) / 255.0F;
    }
}
