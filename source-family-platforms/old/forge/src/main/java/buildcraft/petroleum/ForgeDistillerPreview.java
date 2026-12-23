package buildcraft.petroleum;

import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;

final class ForgeDistillerPreview {
    private ForgeDistillerPreview() {}

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(ForgeDistillerPreview::tick);
        MinecraftForge.EVENT_BUS.addListener(ForgeDistillerPreview::render);
        MinecraftForge.EVENT_BUS.addListener(ForgeDistillerPreview::hud);
        MinecraftForge.EVENT_BUS.addListener(ForgeDistillerPreview::outline);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) DistillerPreviewRenderer.tick();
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
        var gui = event.getGuiGraphics();
        DistillerPreviewRenderer.ring(gui.guiWidth(),gui.guiHeight(),gui::fill);
    }
}
