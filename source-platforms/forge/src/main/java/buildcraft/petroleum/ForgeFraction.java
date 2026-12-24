package buildcraft.petroleum;

import buildcraft.lib.fluid.BCFluid;
import buildcraft.energy.fluid.BCLiquidBlock;
import buildcraft.energy.fluid.BCFluidType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Rarity;
import java.util.function.Consumer;
import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class ForgeFraction {
    private static final DeferredRegister<FluidType> TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Petroleum.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, Petroleum.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Petroleum.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);

    static final class Phase {
        private final RegistryObject<FluidType> type;
        final RegistryObject<ForgeFlowingFluid> source;
        final RegistryObject<ForgeFlowingFluid> flowing;
        private final RegistryObject<LiquidBlock> block;
        final RegistryObject<BucketItem> bucket;

        final PetroleumFraction fraction;
        private Phase(PetroleumFraction fraction) {
            this.fraction = fraction;
            String id = fraction.id;
            type = TYPES.register(id, () -> fraction.isGas()
                ? new BCFluidType(FluidType.Properties.create()
                    .descriptionId("fluid_type." + Petroleum.ID + "." + id)
                    .density(fraction.density).viscosity(fraction.viscosity).temperature(fraction.temperature)
                    .canSwim(false).supportsBoating(false).canConvertToSource(false).rarity(Rarity.UNCOMMON)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY),
                    new ResourceLocation(Petroleum.ID, fraction.stillSprite()),
                    new ResourceLocation(Petroleum.ID, fraction.flowSprite()),
                    0xFFFFFFFF, fraction.fogColor, fraction.fogEnd)
                : new FluidType(FluidType.Properties.create().descriptionId("fluid_type." + Petroleum.ID + "." + id).density(fraction.density).viscosity(fraction.viscosity)
                    .temperature(fraction.temperature).canSwim(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
                    @Override
                    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                        consumer.accept(ForgeFractionClient.extensions(fraction));
                    }
                });
            source = FLUIDS.register(id, () -> fraction.isGas() ? new BCFluid.Source(flowProperties()) : new ForgeFlowingFluid.Source(flowProperties()));
            flowing = FLUIDS.register("flowing_" + id, () -> fraction.isGas() ? new BCFluid.Flowing(flowProperties()) : new ForgeFlowingFluid.Flowing(flowProperties()));
            block = BLOCKS.register(id, () -> fraction.isGas()
                ? new BCLiquidBlock(source, ForgeFractionBlock.properties(fraction), false, 100, 250)
                : new LiquidBlock(source, ForgeFractionBlock.properties(fraction)) {
                @Override
                public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                    entity.makeStuckInBlock(state, fraction.contactDrag);
                    if (fraction.feedsFire && entity.isOnFire() && !level.isClientSide()) {
                        entity.lavaHurt();
                    }
                }
            });
            bucket = ITEMS.register(id + "_bucket",
                () -> new BucketItem(source, ForgePetroleumTab.itemProperties(new Item.Properties()).stacksTo(1).craftRemainder(Items.BUCKET)));
        }

        private ForgeFlowingFluid.Properties flowProperties() {
            return new ForgeFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket)
                .tickRate(fraction.tickDelay).slopeFindDistance(fraction.slopeDistance).levelDecreasePerBlock(fraction.levelDrop);
        }
    }

    static final Map<PetroleumFraction, Phase> FRACTIONS = new EnumMap<>(PetroleumFraction.class);
    static {
        for (PetroleumFraction fraction : PetroleumFraction.values()) FRACTIONS.put(fraction, new Phase(fraction));
    }

    private ForgeFraction() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
