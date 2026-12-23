package buildcraft.petroleum;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;

public final class DistillerGhostRenderer {
    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DistillerGhostModern.tick());
        NeoForge.EVENT_BUS.addListener((ExtractBlockOutlineRenderStateEvent event) -> {
            if (DistillerClientPreview.suppressBlockOutline(event.getBlockPos())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((SubmitCustomGeometryEvent event) -> DistillerGhostModern.submit(
            event.getPoseStack(), event.getSubmitNodeCollector(), event.getLevelRenderState().cameraRenderState.pos));
        NeoForge.EVENT_BUS.addListener((RenderHudEvent.Post event) -> {
            var graphics=event.getGuiGraphics();
            DistillerGhostModern.hud(graphics.guiWidth(),graphics.guiHeight(),graphics::fill);
        });
    }
}
