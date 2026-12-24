package buildcraft.petroleum;

import buildcraft.lib.fluid.BCFluid;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class NeoFraction {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Petroleum.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Petroleum.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    static final class Phase {
        final DeferredHolder<FluidType, FluidType> type;
        final DeferredHolder<Fluid, BaseFlowingFluid> source;
        final DeferredHolder<Fluid, BaseFlowingFluid> flowing;
        private final DeferredBlock<LiquidBlock> block;
        final DeferredItem<BucketItem> bucket;

        final PetroleumFraction fraction;
        private Phase(PetroleumFraction fraction) {
            this.fraction = fraction;
            String id = fraction.id;
            type = TYPES.register(id, () -> fraction.isGas() ? NeoGasType.create(fraction) : new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid_type." + Petroleum.ID + "." + id)
                    .density(fraction.density).viscosity(fraction.viscosity).temperature(fraction.temperature)
                    .canSwim(false).supportsBoating(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
            source = FLUIDS.register(id, () -> fraction.isGas() ? new BCFluid.Source(fluidProperties()) : new BaseFlowingFluid.Source(fluidProperties()));
            flowing = FLUIDS.register("flowing_" + id, () -> fraction.isGas() ? new BCFluid.Flowing(fluidProperties()) : new BaseFlowingFluid.Flowing(fluidProperties()));
            block = BLOCKS.registerBlock(id, props -> NeoFractionBlock.create(source.get(), props, fraction));
            bucket = ITEMS.registerItem(id + "_bucket",
                    props -> new BucketItem(source.get(), props.stacksTo(1).craftRemainder(Items.BUCKET)));
        }

        private BaseFlowingFluid.Properties fluidProperties() {
            return new BaseFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket)
                    .tickRate(fraction.tickDelay).slopeFindDistance(fraction.slopeDistance)
                    .levelDecreasePerBlock(fraction.levelDrop).explosionResistance(100F);
        }
    }

    static final Map<PetroleumFraction, Phase> FRACTIONS = new EnumMap<>(PetroleumFraction.class);
    static {
        for (PetroleumFraction fraction : PetroleumFraction.values()) FRACTIONS.put(fraction, new Phase(fraction));
    }

    private NeoFraction() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
