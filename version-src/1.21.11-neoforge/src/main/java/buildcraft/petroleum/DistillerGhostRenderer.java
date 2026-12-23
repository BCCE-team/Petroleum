package buildcraft.petroleum;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

public final class DistillerGhostRenderer {
    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> DistillerGhostModern.tick());
        NeoForge.EVENT_BUS.addListener((ExtractBlockOutlineRenderStateEvent event) -> {
            if (DistillerClientPreview.suppressBlockOutline(event.getBlockPos())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent.AfterEntities event) -> DistillerGhostModern.draw(
            event.getPoseStack(), net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource(), event.getLevelRenderState().cameraRenderState.pos));
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> {
            var graphics=event.getGuiGraphics();
            DistillerGhostModern.hud(graphics.guiWidth(),graphics.guiHeight(),graphics::fill);
        });
    }
}
