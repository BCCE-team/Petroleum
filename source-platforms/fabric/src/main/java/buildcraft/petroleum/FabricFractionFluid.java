package buildcraft.petroleum;

import buildcraft.lib.fluid.BCFluid;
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

abstract class FabricFractionFluid extends FlowingFluid {
    private final FabricFraction phase;

    private FabricFractionFluid(FabricFraction phase) { this.phase = phase; }

    static FlowingFluid source(FabricFraction phase) {
        if (phase.fraction.isGas()) return gas(phase, true);
        return new Source(phase);
    }

    private static BCFluid gas(FabricFraction phase, boolean source) {
        var properties = new BCFluid.Properties(() -> phase.source, () -> phase.flowing,
                () -> phase.block, () -> phase.bucket)
                .density(phase.fraction.density).heat(0).tickDelay(phase.fraction.tickDelay)
                .flammable(true);
        BCFluid fluid = source ? new BCFluid.Source(properties) : new BCFluid.Flowing(properties);
        return fluid.setColour(phase.fraction.fogColor, phase.fraction.fogColor);
    }

    static FlowingFluid registerFlowing(FabricFraction phase) {
        return Registry.register(BuiltInRegistries.FLUID, FabricBitumenPlatform.id("flowing_" + phase.id), phase.fraction.isGas() ? gas(phase, false) : new Flowing(phase));
    }

    @Override public Fluid getSource() { return phase.source; }
    @Override public Fluid getFlowing() { return phase.flowing; }
    @Override public Item getBucket() { return phase.bucket; }

    @Override
    public boolean isSame(Fluid other) { return other == getSource() || other == getFlowing(); }

    // Minecraft 1.20.1 and 1.21.1 use Level; 1.21.11 through 26.3 use ServerLevel.
    protected boolean canConvertToSource(Level level) { return false; }
    protected boolean canConvertToSource(ServerLevel level) { return false; }

    @Override public int getTickDelay(LevelReader level) { return phase.fraction.tickDelay; }
    @Override protected int getSlopeFindDistance(LevelReader level) { return phase.fraction.slopeDistance; }
    @Override protected int getDropOff(LevelReader level) { return phase.fraction.levelDrop; }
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

    private static final class Source extends FabricFractionFluid {
        private Source(FabricFraction phase) { super(phase); }
        @Override public boolean isSource(FluidState state) { return true; }
        @Override public int getAmount(FluidState state) { return 8; }
    }

    private static final class Flowing extends FabricFractionFluid {
        private Flowing(FabricFraction phase) {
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
