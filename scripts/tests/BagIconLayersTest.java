package buildcraft.petroleum;

final class BagIconLayersTest {
    public static void main(String[] args) {
        // Both real legacy renderers add +150 Z to their respective offsets
        // (ItemRenderer adds +50 and then +100; GuiGraphics adds +150).
        checkDepth(250, BagIconLayers.LEGACY_ITEM_BLIT_OFFSET + 150);
        checkDepth(250, BagIconLayers.GRAPHICS_ITEM_POSE_OFFSET + 150);
        System.out.println("Selected item planes and front are correctly ordered.");
    }

    private static void checkDepth(int back, int item) {
        // Reserve enough space for the depth of regular 3D block/item models.
        if (back + 16 >= item - 16 || item + 16 >= BagIconLayers.FRONT_Z
                || BagIconLayers.FRONT_Z >= 400)
            throw new AssertionError("Overlapping bag render planes: " + back + ", "
                    + item + ", " + BagIconLayers.FRONT_Z);
    }
}
