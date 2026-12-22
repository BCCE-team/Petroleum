package buildcraft.petroleum;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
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

final class ForgeBitumen {
    static final ResourceLocation STILL = new ResourceLocation(Petroleum.ID, Bitumen.STILL_SPRITE);
    static final ResourceLocation FLOW = new ResourceLocation(Petroleum.ID, Bitumen.FLOW_SPRITE);
    private static final DeferredRegister<FluidType> TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Petroleum.ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, Petroleum.ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Petroleum.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Petroleum.ID);

    private static final class Phase {
        private final RegistryObject<FluidType> type;
        private final RegistryObject<ForgeFlowingFluid.Source> source;
        private final RegistryObject<ForgeFlowingFluid.Flowing> flowing;
        private final RegistryObject<LiquidBlock> block;
        private final RegistryObject<BucketItem> bucket;

        private Phase(String id, int temperature) {
            type = TYPES.register(id, () ->
                new FluidType(FluidType.Properties.create().density(Bitumen.DENSITY).viscosity(Bitumen.VISCOSITY)
                    .temperature(temperature).canSwim(false).canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)) {
                    @Override
                    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                        consumer.accept(ForgeBitumenClient.extensions(temperature));
                    }
                });
            source = FLUIDS.register(id, () -> new ForgeFlowingFluid.Source(flowProperties()));
            flowing = FLUIDS.register("flowing_" + id, () -> new ForgeFlowingFluid.Flowing(flowProperties()));
            block = BLOCKS.register(id, () -> new LiquidBlock(source, ForgeBitumenBlock.properties()) {
                @Override
                public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                    entity.makeStuckInBlock(state, Bitumen.CONTACT_DRAG);
                    if (Bitumen.BOILING_ID.equals(id)) {
                        entity.lavaHurt();
                    }
                }
            });
            bucket = ITEMS.register(id + "_bucket",
                () -> new BucketItem(source, ForgePetroleumTab.itemProperties(new Item.Properties()).stacksTo(1).craftRemainder(Items.BUCKET)));
        }

        private ForgeFlowingFluid.Properties flowProperties() {
            return new ForgeFlowingFluid.Properties(type, source, flowing).block(block).bucket(bucket)
                .tickRate(Bitumen.TICK_DELAY).slopeFindDistance(Bitumen.SLOPE_DISTANCE).levelDecreasePerBlock(Bitumen.LEVEL_DROP);
        }
    }

    private static final Phase NORMAL = new Phase(Bitumen.ID, Bitumen.TEMPERATURE);
    private static final Phase HOT = new Phase(Bitumen.HOT_ID, Bitumen.HOT_TEMPERATURE);
    private static final Phase BOILING = new Phase(Bitumen.BOILING_ID, Bitumen.BOILING_TEMPERATURE);

    private ForgeBitumen() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        FLUIDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }
}
