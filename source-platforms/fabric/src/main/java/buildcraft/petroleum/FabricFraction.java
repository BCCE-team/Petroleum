package buildcraft.petroleum;

import java.util.EnumMap;
import java.util.Map;

import buildcraft.lib.fluid.FabricFluidProperties;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;

final class FabricFraction {
    static final Map<PetroleumFraction, FabricFraction> FRACTIONS = new EnumMap<>(PetroleumFraction.class);
    static {
        for (PetroleumFraction fraction : PetroleumFraction.values()) FRACTIONS.put(fraction, new FabricFraction(fraction));
    }
    final String id;
    final PetroleumFraction fraction;
    FlowingFluid source;
    FlowingFluid flowing;
    LiquidBlock block;
    BucketItem bucket;

    private FabricFraction(PetroleumFraction fraction) {
        this.fraction = fraction;
        this.id = fraction.id;
    }

    static void register() {
        FRACTIONS.values().forEach(FabricFraction::registerPhase);
    }

    private void registerPhase() {
        source = Registry.register(BuiltInRegistries.FLUID, FabricBitumenPlatform.id(id), FabricFractionFluid.source(this));
        flowing = FabricFractionFluid.registerFlowing(this);
        block = Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(id), FabricFractionPlatform.block(source, fraction));
        bucket = Registry.register(BuiltInRegistries.ITEM, FabricBitumenPlatform.id(id + "_bucket"), FabricBitumenPlatform.bucket(source, id));

        var attributes = new FluidVariantAttributeHandler() {
            @Override
            public Component getName(FluidVariant variant) {
                return Component.translatable("fluid_type." + Petroleum.ID + "." + id);
            }

            @Override
            public int getViscosity(FluidVariant variant, Level level) {
                return fraction.viscosity;
            }

            @Override
            public int getTemperature(FluidVariant variant) {
                return fraction.temperature;
            }

            @Override
            public boolean isLighterThanAir(FluidVariant variant) {
                return fraction.isGas();
            }
        };
        FluidVariantAttributes.register(source, attributes);
        if (flowing != source) FluidVariantAttributes.register(flowing, attributes);
        // BCCE's own pipe/pump helpers use a physical registry in addition to Fabric attributes.
        FabricFluidProperties.registerViscosity(source, fraction.viscosity);
        FabricFluidProperties.registerDensity(source, fraction.density);
        if (flowing != source) FabricFluidProperties.registerDensity(flowing, fraction.density);
    }
}
