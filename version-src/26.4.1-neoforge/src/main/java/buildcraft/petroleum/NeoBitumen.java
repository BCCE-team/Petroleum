package buildcraft.petroleum;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The native 26.4 fluid API stores source and flowing levels in a single registry entry. */
final class NeoBitumen {
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Petroleum.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    static final class Phase {
        final String id;
        final int temperature;
        final DeferredHolder<Fluid, BaseFlowingFluid> source;
        private final DeferredBlock<LiquidBlock> block;
        final DeferredItem<BucketItem> bucket;

        private Phase(String id, int temperature) {
            this.id = id;
            this.temperature = temperature;
            source = FLUIDS.register(id, () -> new BitumenFluid(this));
            block = BLOCKS.registerBlock(id,
                    props -> new NeoBitumenBlock(source.get(), props.pushReaction(PushReaction.POPPED),
                            Bitumen.BOILING_ID.equals(id)));
            bucket = ITEMS.registerItem(id + "_bucket",
                    props -> new BucketItem(source.get(), props.stacksTo(1).craftRemainder(Items.BUCKET)));
        }
    }

    static final Phase NORMAL = new Phase(Bitumen.ID, Bitumen.TEMPERATURE);
    static final Phase HOT = new Phase(Bitumen.HOT_ID, Bitumen.HOT_TEMPERATURE);
    static final Phase BOILING = new Phase(Bitumen.BOILING_ID, Bitumen.BOILING_TEMPERATURE);

    private NeoBitumen() {}

    static void register(IEventBus bus) {
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private static final class BitumenFluid extends BaseFlowingFluid {
        private final Phase phase;

        BitumenFluid(Phase phase) {
            super(Fluid.Properties.of()
                    .bucketItem(ResourceKey.create(Registries.ITEM, phase.bucket.getId()))
                    .soundEvent(SoundEvents.BUCKET_FILL)
                    .drag(0.65F).explosionResistance(100F), phase.block);
            this.phase = phase;
        }

        // NeoForge no longer has a FluidType registry in these versions.
        public int getTemperature() { return phase.temperature; }

        @Override
        public String getDescriptionId() {
            return "fluid_type." + Petroleum.ID + "." + phase.id;
        }

        @Override
        public int getTickDelay(LevelReader level) {
            return Bitumen.TICK_DELAY;
        }

        @Override
        protected int getSlopeFindDistance(LevelReader level) {
            return Bitumen.SLOPE_DISTANCE;
        }

        @Override
        protected int getDropOff(LevelReader level) {
            return Bitumen.LEVEL_DROP;
        }
    }
}
