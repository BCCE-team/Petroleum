package buildcraft.petroleum;

import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

final class NeoDistillerPreview {
    private NeoDistillerPreview() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DistillerPreviewRenderer.tick());
        NeoForge.EVENT_BUS.addListener(NeoDistillerPreview::render);
        NeoForge.EVENT_BUS.addListener(NeoDistillerPreview::hud);
        NeoForge.EVENT_BUS.addListener(NeoDistillerPreview::outline);
    }
    private static void render(RenderLevelStageEvent event) {
        if (event.getStage()==RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            DistillerPreviewRenderer.render(event.getPoseStack(),event.getCamera());
        }
    }
    private static void outline(RenderHighlightEvent.Block event) {
        if (DistillerClientPreview.suppressBlockOutline(event.getTarget().getBlockPos())) {
            event.setCanceled(true);
        }
    }

    private static void hud(RenderGuiEvent.Post event) {
        var gui=event.getGuiGraphics();
        DistillerPreviewRenderer.ring(gui.guiWidth(),gui.guiHeight(),gui::fill);
    }
}
