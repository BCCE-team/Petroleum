package buildcraft.petroleum;

import java.util.function.IntFunction;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

final class HotAsphaltBlock extends AsphaltNeighborBlock {
    private static final IntegerProperty COOLING = IntegerProperty.create("cooling", 0, AsphaltCooling.STEPS - 1);
    private static final BooleanProperty RAIN_EXPOSED = BooleanProperty.create("rain_exposed");

    private final Supplier<? extends Block> asphalt;
    private final IntFunction<? extends Block> cracked;

    HotAsphaltBlock(Properties properties, Supplier<? extends Block> asphalt, IntFunction<? extends Block> cracked) {
        super(properties);
        this.asphalt = asphalt;
        this.cracked = cracked;
        registerDefaultState(stateDefinition.any().setValue(COOLING, 0).setValue(RAIN_EXPOSED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COOLING, RAIN_EXPOSED);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        // Reuse vanilla damage, including sneaking and the version's equipment exceptions.
        Blocks.MAGMA_BLOCK.stepOn(level, pos, state, entity);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!oldState.is(this) && level instanceof ServerLevel server && !quench(server, pos)) {
            schedule(server, pos, state);
        }
    }

    @Override
    void asphaltNeighborChanged(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            quench(server, pos);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (quench(level, pos)) return;
        boolean rainExposed = state.getValue(RAIN_EXPOSED) || level.isRainingAt(pos.above());
        int cooling = state.getValue(COOLING) + 1;
        if (cooling == AsphaltCooling.STEPS) {
            finish(level, pos, AsphaltCooling.crackChance(false, rainExposed));
        } else {
            schedule(level, pos, state.setValue(COOLING, cooling).setValue(RAIN_EXPOSED, rainExposed));
        }
    }

    private void schedule(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos air = pos.above();
        boolean rain = level.isRainingAt(air);
        if (rain) state = state.setValue(RAIN_EXPOSED, true);
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        float temperature = AsphaltCooling.airTemperature(level.getBiome(air).value().getBaseTemperature(),
                air.getY(), level.getSeaLevel());
        level.scheduleTick(pos, this, AsphaltCooling.stepTicks(temperature, rain));
    }

    private boolean quench(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(this)) return true;
        for (Direction side : Direction.values()) {
            BlockPos neighbor = pos.relative(side);
            if (level.hasChunkAt(neighbor) && level.getFluidState(neighbor).is(FluidTags.WATER)) {
                finish(level, pos, AsphaltCooling.crackChance(true, false));
                return true;
            }
        }
        return false;
    }

    private void finish(ServerLevel level, BlockPos pos, float crackChance) {
        var random = level.getRandom();
        boolean cracks = crackChance > 0 && random.nextFloat() < crackChance;
        Block result = cracks ? cracked.apply(random.nextInt(AsphaltBlocks.CRACKED_VARIANTS.size())) : asphalt.get();
        level.setBlockAndUpdate(pos, result.defaultBlockState());
    }
}
