package buildcraft.petroleum;

import buildcraft.lib.client.render.fluid.RisingGasRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;

public final class PetroleumFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricBagClient.register();
        PlasticBlocks.forEachTransparent(block -> BlockRenderLayerMap.putBlock(block, ChunkSectionLayer.TRANSLUCENT));
        var handler = new SimpleFluidRenderHandler(
                FabricBitumenPlatform.id(Bitumen.STILL_SPRITE),
                FabricBitumenPlatform.id(Bitumen.FLOW_SPRITE));
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.NORMAL.source, FabricBitumen.NORMAL.flowing, handler);
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.HOT.source, FabricBitumen.HOT.flowing, handler);
        FluidRenderHandlerRegistry.INSTANCE.register(FabricBitumen.BOILING.source, FabricBitumen.BOILING.flowing, handler);
        for (FabricFraction fraction : FabricFraction.FRACTIONS.values()) {
            var fractionHandler = new SimpleFluidRenderHandler(
                    FabricBitumenPlatform.id(fraction.fraction.stillSprite()), FabricBitumenPlatform.id(fraction.fraction.flowSprite()));
            if (fraction.fraction.isGas()) {
                fractionHandler = new SimpleFluidRenderHandler(
                    FabricBitumenPlatform.id(fraction.fraction.stillSprite()), FabricBitumenPlatform.id(fraction.fraction.flowSprite())) {
                    @Override
                    public void renderFluid(net.minecraft.core.BlockPos pos, net.minecraft.world.level.BlockAndTintGetter level,
                            com.mojang.blaze3d.vertex.VertexConsumer consumer,
                            net.minecraft.world.level.block.state.BlockState block, net.minecraft.world.level.material.FluidState state) {
                        var sprites = getFluidSprites(level, pos, state);
                        RisingGasRenderer.render(level, pos, consumer, state, sprites[0], sprites[1],
                            0xff000000 | getFluidColor(level, pos, state));
                    }
                };
            }
            FluidRenderHandlerRegistry.INSTANCE.register(fraction.source, fraction.flowing, fractionHandler);
            BlockRenderLayerMap.putFluids(ChunkSectionLayer.TRANSLUCENT, fraction.source, fraction.flowing);
        }
    }
}
