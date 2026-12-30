package buildcraft.petroleum;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Same atlas and exposed surface geometry as the static model, without internal faces. */
public final class DistillerPreviewMesh {
    public static final String TEXTURE = "block/atmospheric_distiller_atlas";
    /** x, y, z (block units), u, v; four vertices per exterior quad. */
    public static final float[] VERTICES = load("atmospheric_distiller");
    public static final String CRACKER_TEXTURE = "block/cracking_unit";
    private static final float[] CRACKER_VERTICES = load("cracking_unit");
    public static final String POLYMERIZER_TEXTURE = "block/polymerization_unit";
    private static final float[] POLYMERIZER_VERTICES=load("polymerization_unit");
    public static final String PRESS_TEXTURE = "block/plastic_press";
    private static final float[] PRESS_VERTICES=load("plastic_press");
    public static final String PURIFIER_TEXTURE = "block/fuel_purifier";
    private static final float[] PURIFIER_VERTICES=load("fuel_purifier");
    public static final String VACUUM_TEXTURE = "block/vacuum_distiller";
    private static final float[] VACUUM_VERTICES=load("vacuum_distiller");
    static final float[] PRESS_HEAD=load("plastic_press_head");
    static final float[] PRESS_SHUTTLE=load("plastic_press_shuttle");
    static final float[] PRESS_RAM=load("plastic_press_ram");
    static float[] vertices(MachineLayout layout) { return switch(layout) {case VACUUM -> VACUUM_VERTICES; case PRESS -> PRESS_VERTICES; case PURIFIER -> PURIFIER_VERTICES; case POLYMERIZER -> POLYMERIZER_VERTICES; case CRACKER -> CRACKER_VERTICES; case DISTILLER -> VERTICES;}; }
    private DistillerPreviewMesh() {}

    private static float[] load(String name) {
        try (InputStream stream = DistillerPreviewMesh.class.getResourceAsStream(
                "/assets/buildcraftpetroleum/preview/"+name+".mesh")) {
            if (stream == null) throw new IllegalStateException("Missing distiller preview mesh");
            byte[] data = stream.readAllBytes();
            if (data.length == 0 || data.length % 80 != 0) throw new IllegalStateException("Invalid distiller preview mesh");
            float[] values = new float[data.length / 4];
            ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN).asFloatBuffer().get(values);
            return values;
        } catch (IOException e) {
            throw new IllegalStateException("Could not read distiller preview mesh", e);
        }
    }
}
