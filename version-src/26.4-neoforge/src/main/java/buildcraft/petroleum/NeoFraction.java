package buildcraft.petroleum;

import buildcraft.lib.fluid.BCFluid;
import buildcraft.energy.fluid.BCFluidType;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.SoundActions;
import java.util.EnumMap;
import java.util.Map;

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
final class NeoFraction {
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Petroleum.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Petroleum.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Petroleum.ID);

    static final class Phase {
        final String id;
        final int temperature;
        final DeferredHolder<Fluid, BaseFlowingFluid> source;
        private final DeferredBlock<LiquidBlock> block;
        final DeferredItem<BucketItem> bucket;

        final PetroleumFraction fraction;
        private Phase(PetroleumFraction fraction) {
            this.fraction = fraction;
            String id = fraction.id;
            this.id = id;
            this.temperature = fraction.temperature;
            source = FLUIDS.register(id, this::createFluid);
            block = BLOCKS.registerBlock(id,
                    props -> NeoFractionBlock.create(source.get(), props.pushReaction(PushReaction.POPPED),
                            fraction));
            bucket = ITEMS.registerItem(id + "_bucket",
                    props -> new BucketItem(source.get(), props.stacksTo(1).craftRemainder(Items.BUCKET)));
        }

        private BaseFlowingFluid createFluid() {
            if (fraction.isGas()) {
                return new BCFluid(Fluid.Properties.of()
                        .bucketItem(ResourceKey.create(Registries.ITEM, bucket.getId()))
                        .descriptionId("fluid_type." + Petroleum.ID + "." + id)
                        .supportsBoating(false)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                        .soundEvent(SoundEvents.BUCKET_FILL).drag(fraction.drag).explosionResistance(100F), block,
                        new BCFluidType(fraction.density, fraction.viscosity, fraction.temperature,
                            Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.stillSprite()),
                            Identifier.fromNamespaceAndPath(Petroleum.ID, fraction.flowSprite()),
                            0xFFFFFFFF, fraction.fogColor, fraction.fogEnd), fraction.tickDelay);
            }
            return new FractionFluid(this);
        }
    }

    static final Map<PetroleumFraction, Phase> FRACTIONS = new EnumMap<>(PetroleumFraction.class);
    static {
        for (PetroleumFraction fraction : PetroleumFraction.values()) FRACTIONS.put(fraction, new Phase(fraction));
    }

    private NeoFraction() {}

    static void register(IEventBus bus) {
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    private static final class FractionFluid extends BaseFlowingFluid {
        private final Phase phase;

        FractionFluid(Phase phase) {
            super(Fluid.Properties.of()
                    .bucketItem(ResourceKey.create(Registries.ITEM, phase.bucket.getId()))
                    .soundEvent(SoundEvents.BUCKET_FILL)
                    .drag(phase.fraction.drag).explosionResistance(100F), phase.block);
            this.phase = phase;
        }

        // NeoForge no longer has a FluidType registry in these versions.
        public int getTemperature() { return phase.temperature; }

        // NeoForge adds this method to the vanilla Fluid API.
        public String getDescriptionId() {
            return "fluid_type." + Petroleum.ID + "." + phase.id;
        }

        @Override
        public int getTickDelay(LevelReader level) {
            return phase.fraction.tickDelay;
        }

        @Override
        protected int getSlopeFindDistance(LevelReader level) {
            return phase.fraction.slopeDistance;
        }

        @Override
        protected int getDropOff(LevelReader level) {
            return phase.fraction.levelDrop;
        }
    }
}
