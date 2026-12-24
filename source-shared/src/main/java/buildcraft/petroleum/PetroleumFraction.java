package buildcraft.petroleum;

import net.minecraft.world.phys.Vec3;

/** Gameplay properties of the five atmospheric fractions, ordered lightest to heaviest.
 * Petroleum gas uses the same physical properties and world movement as BCCE cold gaseous fuel.
 */
public enum PetroleumFraction {
    PETROLEUM_GAS("petroleum_gas", -300, 500, 300, 2, 4, 1, .8F, 1, 1, 0xC8D6DB, 5F, true),
    NAPHTHA("naphtha", 700, 400, 300, 6, 4, 1, .92F, .94, .80, 0xD5C98B, 12F, true),
    KEROSENE_FRACTION("kerosene_fraction", 810, 1500, 310, 9, 4, 1, .88F, .90, .70, 0xBFAB5E, 9F, true),
    GAS_OIL("gas_oil", 870, 3500, 320, 16, 3, 2, .80F, .78, .50, 0x8B572F, 5F, false),
    MAZUT("mazut", 1000, 8500, 340, 34, 2, 3, .70F, .60, .30, 0x36251D, 2.5F, false);

    public final String id;
    public final int density, viscosity, temperature, tickDelay, slopeDistance, levelDrop, fogColor;
    public final float drag, fogEnd;
    public final Vec3 contactDrag;
    public final boolean feedsFire;

    PetroleumFraction(String id, int density, int viscosity, int temperature, int tickDelay,
            int slopeDistance, int levelDrop, float drag, double horizontal, double vertical,
            int fogColor, float fogEnd, boolean feedsFire) {
        this.id = id;
        this.density = density;
        this.viscosity = viscosity;
        this.temperature = temperature;
        this.tickDelay = tickDelay;
        this.slopeDistance = slopeDistance;
        this.levelDrop = levelDrop;
        this.drag = drag;
        this.contactDrag = new Vec3(horizontal, vertical, horizontal);
        this.fogColor = fogColor;
        this.fogEnd = fogEnd;
        this.feedsFire = feedsFire;
    }

    public boolean isGas() { return this == PETROLEUM_GAS; }

    public String stillSprite() { return "blocks/fluids/" + id + "/still"; }
    public String flowSprite() { return "blocks/fluids/" + id + "/flow"; }

    public static PetroleumFraction byId(String id) {
        for (PetroleumFraction fraction : values()) if (fraction.id.equals(id)) return fraction;
        return null;
    }
}
