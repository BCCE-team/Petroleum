package buildcraft.petroleum;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.resources.Identifier;

public final class DistillerGhostRenderer {
    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> DistillerGhostModern.tick());
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) ->
            !DistillerClientPreview.suppressBlockOutline(outline.pos()));
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> DistillerGhostModern.submit(
            context.matrices(), context.commandQueue(), context.worldState().cameraRenderState.pos));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("buildcraftpetroleum", "assembly_progress"),
            (graphics, delta) -> DistillerGhostModern.hud(graphics.guiWidth(),graphics.guiHeight(),graphics::fill));
    }
}
