package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;

final class FabricDistillerPreview {
    private FabricDistillerPreview() {}

    static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> DistillerPreviewRenderer.tick());
        WorldRenderEvents.LAST.register(context -> DistillerPreviewRenderer.render(context.matrixStack(), context.camera()));
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) ->
                !DistillerClientPreview.suppressBlockOutline(outline.blockPos()));
        HudRenderCallback.EVENT.register((gui,delta) ->
                DistillerPreviewRenderer.ring(gui.guiWidth(),gui.guiHeight(),gui::fill));
    }
}
