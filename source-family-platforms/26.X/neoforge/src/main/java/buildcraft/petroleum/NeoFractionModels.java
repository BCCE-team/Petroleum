package buildcraft.petroleum;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.fluid.FluidTintSources;

@EventBusSubscriber(modid = Petroleum.ID, value = Dist.CLIENT)
public final class NeoFractionModels {
    private NeoFractionModels() {}

    @SubscribeEvent
    public static void registerModels(RegisterFluidModelsEvent event) {
        for (NeoFraction.Phase phase : NeoFraction.FRACTIONS.values()) {
            event.register(model(phase.fraction), phase.source.get(), phase.flowing.get());
        }
    }

    private static FluidModel.Unbaked model(PetroleumFraction fraction) {
        if (fraction.isGas()) {
            return new FluidModel.Unbaked(
                new Material(Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.stillSprite())),
                new Material(Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.flowSprite())),
                null, FluidTintSources.constant(0xFFFFFFFF),
                (renderer, state, level, pos, output, block) ->
                    buildcraft.lib.client.render.fluid.RisingGasRenderer.renderModern(level, pos, output, state, 0xFFFFFFFF));
        }
        return new FluidModel.Unbaked(
                new Material(Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.stillSprite())), new Material(Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.flowSprite())),
                null, FluidTintSources.constant(0xFFFFFFFF));
    }
}
