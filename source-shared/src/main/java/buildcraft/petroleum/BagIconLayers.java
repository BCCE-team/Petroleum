package buildcraft.petroleum;

/** Depths relative to the container GUI: background < selected item < front < tooltips. */
final class BagIconLayers {
    private BagIconLayers() {}

    // Vanilla slot depth: 250 on both legacy APIs (slot offset 100 + item 150).
    // Both renderFakeItem implementations add 150 to the specified offset.
    static final int LEGACY_ITEM_BLIT_OFFSET = 140;
    static final int GRAPHICS_ITEM_POSE_OFFSET = 140;
    // Leave room for 3D items' depth (including block models) and the main
    // tooltip at Z=400. The old 200+150=350 item plane intersected the front.
    static final int FRONT_Z = 370;
}
