package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

abstract class FabricBitumenFluid extends FlowingFluid {
    private final FabricBitumen phase;

    private FabricBitumenFluid(FabricBitumen phase) { this.phase = phase; }

    static FlowingFluid source(FabricBitumen phase) { return new Source(phase); }

    static FlowingFluid registerFlowing(FabricBitumen phase) {
        return Registry.register(BuiltInRegistries.FLUID, FabricBitumenPlatform.id("flowing_" + phase.id), new Flowing(phase));
    }

    @Override public Fluid getSource() { return phase.source; }
    @Override public Fluid getFlowing() { return phase.flowing; }
    @Override public Item getBucket() { return phase.bucket; }

    @Override
    public boolean isSame(Fluid other) { return other == getSource() || other == getFlowing(); }

    // Minecraft 1.20.1 and 1.21.1 use Level; 1.21.11 through 26.3 use ServerLevel.
    protected boolean canConvertToSource(Level level) { return false; }
    protected boolean canConvertToSource(ServerLevel level) { return false; }

    @Override public int getTickDelay(LevelReader level) { return Bitumen.TICK_DELAY; }
    @Override protected int getSlopeFindDistance(LevelReader level) { return Bitumen.SLOPE_DISTANCE; }
    @Override protected int getDropOff(LevelReader level) { return Bitumen.LEVEL_DROP; }
    @Override protected float getExplosionResistance() { return 100.0F; }

    @Override
    protected void beforeDestroyingBlock(LevelAccessor level, BlockPos pos, BlockState state) {
        Block.dropResources(state, level, pos, state.hasBlockEntity() ? level.getBlockEntity(pos) : null);
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, Fluid fluid, Direction direction) {
        return direction == Direction.DOWN && !isSame(fluid);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return phase.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    private static final class Source extends FabricBitumenFluid {
        private Source(FabricBitumen phase) { super(phase); }
        @Override public boolean isSource(FluidState state) { return true; }
        @Override public int getAmount(FluidState state) { return 8; }
    }

    private static final class Flowing extends FabricBitumenFluid {
        private Flowing(FabricBitumen phase) {
            super(phase);
            registerDefaultState(defaultFluidState().setValue(LEVEL, 7));
        }

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override public boolean isSource(FluidState state) { return false; }
        @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
    }
}
