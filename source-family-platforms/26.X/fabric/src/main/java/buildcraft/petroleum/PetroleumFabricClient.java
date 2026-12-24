package buildcraft.petroleum;

import buildcraft.lib.client.render.fluid.RisingGasRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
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
        FluidRenderingRegistry.register(FabricBitumen.NORMAL.source, FabricBitumen.NORMAL.flowing, model);
        FluidRenderingRegistry.register(FabricBitumen.HOT.source, FabricBitumen.HOT.flowing, model);
        FluidRenderingRegistry.register(FabricBitumen.BOILING.source, FabricBitumen.BOILING.flowing, model);
        for (FabricFraction fraction : FabricFraction.FRACTIONS.values()) {
            var fractionModel = new FluidModel.Unbaked(
                    new Material(FabricBitumenPlatform.id(fraction.fraction.stillSprite())),
                    new Material(FabricBitumenPlatform.id(fraction.fraction.flowSprite())), null, null);
            if (fraction.fraction.isGas()) {
                FluidRenderingRegistry.register(fraction.source, fraction.flowing, fractionModel, new FluidRenderHandler() {
                    @Override
                    public void renderFluid(FluidRenderer renderer, BlockPos pos, BlockAndTintGetter level,
                            FluidRenderer.Output output, BlockState blockState, FluidState state) {
                        RisingGasRenderer.renderModern(level, pos, output, state, 0xFFFFFFFF);
                    }
                });
            } else {
                FluidRenderingRegistry.register(fraction.source, fraction.flowing, fractionModel);
            }
        }
    }
}
