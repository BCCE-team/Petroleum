package buildcraft.petroleum;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoBitumenModels {
    private NeoBitumenModels() {}

    @SubscribeEvent
    public static void registerModels(RegisterFluidModelsEvent event) {
        event.register(model(), NeoBitumen.NORMAL.source.get(), NeoBitumen.NORMAL.flowing.get());
        event.register(model(), NeoBitumen.HOT.source.get(), NeoBitumen.HOT.flowing.get());
        event.register(model(), NeoBitumen.BOILING.source.get(), NeoBitumen.BOILING.flowing.get());
    }

    private static FluidModel.Unbaked model() {
        return new FluidModel.Unbaked(
                new Material(NeoBitumenClient.STILL), new Material(NeoBitumenClient.FLOW),
                null, FluidTintSources.constant(0xFFFFFFFF));
    }
}
