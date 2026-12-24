package buildcraft.petroleum;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Petroleum.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ForgeBitumenSprites {
    private ForgeBitumenSprites() {}

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (TextureAtlas.LOCATION_BLOCKS.equals(event.getAtlas().location())) {
            event.addSprite(ForgeBitumen.STILL);
            event.addSprite(ForgeBitumen.FLOW);
            for (PetroleumFraction fraction : PetroleumFraction.values()) {
                event.addSprite(new net.minecraft.resources.ResourceLocation(Petroleum.ID, fraction.stillSprite()));
                event.addSprite(new net.minecraft.resources.ResourceLocation(Petroleum.ID, fraction.flowSprite()));
            }
        }
    }
}
