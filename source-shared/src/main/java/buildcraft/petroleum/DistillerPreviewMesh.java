package buildcraft.petroleum;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Same atlas and exposed surface geometry as the static model, without internal faces. */
public final class DistillerPreviewMesh {
    public static final String TEXTURE = "block/atmospheric_distiller_atlas";
    /** x, y, z (block units), u, v; four vertices per exterior quad. */
    public static final float[] VERTICES = load();
    private DistillerPreviewMesh() {}

    private static float[] load() {
        try (InputStream stream = DistillerPreviewMesh.class.getResourceAsStream(
                "/assets/buildcraftpetroleum/preview/atmospheric_distiller.mesh")) {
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
