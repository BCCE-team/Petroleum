package buildcraft.petroleum;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.renderer.RenderType;

public final class PetroleumFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricBagClient.register();
        PlasticBlocks.forEachTransparent(block -> BlockRenderLayerMap.INSTANCE.putBlock(block, RenderType.translucent()));
        var handler = new SimpleFluidRenderHandler(
                FabricBitumenPlatform.id(Bitumen.STILL_SPRITE),
                FabricBitumenPlatform.id(Bitumen.FLOW_SPRITE));
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.NORMAL.source, FabricBitumen.NORMAL.flowing, handler);
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.HOT.source, FabricBitumen.HOT.flowing, handler);
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.BOILING.source, FabricBitumen.BOILING.flowing, handler);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), FabricBitumen.NORMAL.source, FabricBitumen.NORMAL.flowing);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), FabricBitumen.HOT.source, FabricBitumen.HOT.flowing);
        BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(), FabricBitumen.BOILING.source, FabricBitumen.BOILING.flowing);
    }
}
