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
        DistillerPreviewRenderer.ring(event.getWindow().getGuiScaledWidth(),event.getWindow().getGuiScaledHeight(),
                (x1,y1,x2,y2,color) -> net.minecraft.client.gui.GuiComponent.fill(event.getPoseStack(),x1,y1,x2,y2,color));
    }
}
