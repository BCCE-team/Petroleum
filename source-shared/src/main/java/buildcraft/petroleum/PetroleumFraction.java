package buildcraft.petroleum;

import net.minecraft.world.phys.Vec3;

/**
 * Gameplay properties of atmospheric fractions and cracking products.
 * Density is representative of the cooled liquid in kg/m³; viscosity and
 * flow timing are compressed onto the BCCE gameplay scale (water = 1000).
 * This is not a laboratory specification. Octane rating is not a density or
 * viscosity grade, so the three motor gasolines share a physical profile.
 * Petroleum gas retains BCCE cold gaseous fuel's native rising behaviour.
 */
public enum PetroleumFraction {
    PETROLEUM_GAS("petroleum_gas", -300, 500, 300, 2, 4, 1, .8F, 1, 1, 0xC8D6DB, 5F, true),
    NAPHTHA("naphtha", 715, 550, 300, 3, 4, 1, .96F, .96, .98, 0xD5C98B, 12F, true),
    KEROSENE_FRACTION("kerosene_fraction", 800, 1250, 300, 6, 4, 1, .91F, .91, .94, 0xBFAB5E, 9F, true),
    GAS_OIL("gas_oil", 855, 2400, 300, 10, 3, 2, .83F, .86, .88, 0x8B572F, 5F, false),
    MAZUT("mazut", 1010, 8000, 300, 40, 2, 3, .68F, .70, .72, 0x36251D, 2.5F, false),
    POLYMER_FEEDSTOCK("polymer_feedstock", 710, 700, 300, 4, 4, 1, .95F, .94, .96, 0xC8C4A8, 11F, true),
    AI_92("ai_92", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xD9B655, 15F, true),
    AI_95("ai_95", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xB8C78D, 15F, true),
    AI_98("ai_98", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xD5A39A, 15F, true),
    VACUUM_GAS_OIL("vacuum_gas_oil", 930, 4200, 300, 20, 2, 2, .76F, .78, .80, 0x61432D, 3.5F, false),
    LIQUID_PLASTIC("liquid_plastic", 970, 5000, 300, 25, 2, 2, .78F, .80, .83, 0xD6DBDF, 3.5F, false),
    AI_92_EURO_3("ai_92_euro_3", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xE0C880, 15F, true),
    AI_92_EURO_5("ai_92_euro_5", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xEDE0B5, 15F, true),
    AI_95_EURO_3("ai_95_euro_3", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xCBD3A1, 15F, true),
    AI_95_EURO_5("ai_95_euro_5", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xE0E7C3, 15F, true),
    AI_98_EURO_3("ai_98_euro_3", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xDFB9AD, 15F, true),
    AI_98_EURO_5("ai_98_euro_5", 740, 600, 300, 3, 4, 1, .96F, .96, .98, 0xEED3CB, 15F, true),
    DIESEL("diesel", 855, 2400, 300, 10, 3, 2, .83F, .86, .88, 0xB08141, 5F, false),
    DIESEL_EURO_3("diesel_euro_3", 855, 2400, 300, 10, 3, 2, .83F, .86, .88, 0xCAA45F, 5F, false),
    DIESEL_EURO_5("diesel_euro_5", 855, 2400, 300, 10, 3, 2, .83F, .86, .88, 0xE2C688, 5F, false),
    KEROSENE("kerosene", 800, 1250, 300, 6, 4, 1, .91F, .91, .94, 0xD6BF73, 9F, true),
    CLEANED_KEROSENE("cleaned_kerosene", 800, 1250, 300, 6, 4, 1, .91F, .91, .94, 0xE6D79A, 9F, true),
    DEEP_CLEANED_KEROSENE("deep_cleaned_kerosene", 800, 1250, 300, 6, 4, 1, .91F, .91, .94, 0xF5E9BF, 9F, true);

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

    /** Accept only canonical source fluid registry identifiers. */
    static PetroleumFraction byFluidId(String id) {
        String prefix=Petroleum.ID+":";
        return id.startsWith(prefix)?byId(id.substring(prefix.length())):null;
    }

    public static PetroleumFraction byId(String id) {
        for (PetroleumFraction fraction : values()) if (fraction.id.equals(id)) return fraction;
        return null;
    }
}
