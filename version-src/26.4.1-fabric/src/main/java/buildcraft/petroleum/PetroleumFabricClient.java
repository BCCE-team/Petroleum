package buildcraft.petroleum;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;

public final class PetroleumFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricBagClient.register();
        var model = new FluidModel.Unbaked(
                new Material(FabricBitumenPlatform.id(Bitumen.STILL_SPRITE)),
                new Material(FabricBitumenPlatform.id(Bitumen.FLOW_SPRITE)), null, null);
        FluidRenderingRegistry.register(FabricBitumen.NORMAL.source, model);
        FluidRenderingRegistry.register(FabricBitumen.HOT.source, model);
        FluidRenderingRegistry.register(FabricBitumen.BOILING.source, model);
    }
}
