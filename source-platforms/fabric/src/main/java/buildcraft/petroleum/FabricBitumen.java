package buildcraft.petroleum;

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

final class FabricBitumen {
    static final FabricBitumen NORMAL = new FabricBitumen(Bitumen.ID, Bitumen.TEMPERATURE);
    static final FabricBitumen HOT = new FabricBitumen(Bitumen.HOT_ID, Bitumen.HOT_TEMPERATURE);
    static final FabricBitumen BOILING = new FabricBitumen(Bitumen.BOILING_ID, Bitumen.BOILING_TEMPERATURE);
    final String id;
    private final int temperature;
    FlowingFluid source;
    FlowingFluid flowing;
    LiquidBlock block;
    BucketItem bucket;

    private FabricBitumen(String id, int temperature) {
        this.id = id;
        this.temperature = temperature;
    }

    static void register() {
        NORMAL.registerPhase();
        HOT.registerPhase();
        BOILING.registerPhase();
    }

    private void registerPhase() {
        source = Registry.register(BuiltInRegistries.FLUID, FabricBitumenPlatform.id(id), FabricBitumenFluid.source(this));
        flowing = FabricBitumenFluid.registerFlowing(this);
        block = Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(id), FabricBitumenPlatform.block(source, id));
        bucket = Registry.register(BuiltInRegistries.ITEM, FabricBitumenPlatform.id(id + "_bucket"), FabricBitumenPlatform.bucket(source, id));

        var attributes = new FluidVariantAttributeHandler() {
            @Override
            public Component getName(FluidVariant variant) {
                return Component.translatable("fluid_type." + Petroleum.ID + "." + id);
            }

            @Override
            public int getViscosity(FluidVariant variant, Level level) {
                return Bitumen.VISCOSITY;
            }

            @Override
            public int getTemperature(FluidVariant variant) {
                return temperature;
            }

            @Override
            public boolean isLighterThanAir(FluidVariant variant) {
                return false;
            }
        };
        FluidVariantAttributes.register(source, attributes);
        if (flowing != source) FluidVariantAttributes.register(flowing, attributes);
    }
}
