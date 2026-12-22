package buildcraft.petroleum;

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

final class NeoBitumen {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Petroleum.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Petroleum.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    static final class Phase {
        final DeferredHolder<FluidType, FluidType> type;
        final DeferredHolder<Fluid, BaseFlowingFluid.Source> source;
        final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing;
        private final DeferredBlock<LiquidBlock> block;
        final DeferredItem<BucketItem> bucket;

        private Phase(String id, int temperature) {
            type = TYPES.register(id, () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("fluid_type." + Petroleum.ID + "." + id)
                    .density(Bitumen.DENSITY).viscosity(Bitumen.VISCOSITY).temperature(temperature)
                    .canSwim(false).supportsBoating(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));
            source = FLUIDS.register(id, () -> new BaseFlowingFluid.Source(fluidProperties()));
            flowing = FLUIDS.register("flowing_" + id, () -> new BaseFlowingFluid.Flowing(fluidProperties()));
            block = BLOCKS.registerBlock(id, props -> new NeoBitumenBlock(source.get(), props, Bitumen.BOILING_ID.equals(id)));
            bucket = ITEMS.registerItem(id + "_bucket",
                    props -> new BucketItem(source.get(), props.stacksTo(1).craftRemainder(Items.BUCKET)));
        }

        private BaseFlowingFluid.Properties fluidProperties() {
            return new BaseFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket)
                    .tickRate(Bitumen.TICK_DELAY).slopeFindDistance(Bitumen.SLOPE_DISTANCE)
                    .levelDecreasePerBlock(Bitumen.LEVEL_DROP).explosionResistance(100F);
        }
    }

    static final Phase NORMAL = new Phase(Bitumen.ID, Bitumen.TEMPERATURE);
    static final Phase HOT = new Phase(Bitumen.HOT_ID, Bitumen.HOT_TEMPERATURE);
    static final Phase BOILING = new Phase(Bitumen.BOILING_ID, Bitumen.BOILING_TEMPERATURE);

    private NeoBitumen() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
