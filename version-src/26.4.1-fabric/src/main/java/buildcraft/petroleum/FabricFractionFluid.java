package buildcraft.petroleum;

import buildcraft.lib.fluid.BCFluid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

final class FabricFractionFluid extends FlowingFluid {
    private final FabricFraction phase;

    private FabricFractionFluid(FabricFraction phase) {
        super(Properties.of()
                .bucketItem(ResourceKey.create(Registries.ITEM, FabricBitumenPlatform.id(phase.id + "_bucket")))
                .soundEvent(SoundEvents.BUCKET_FILL)
                .explosionResistance(100.0F).drag(phase.fraction.drag));
        this.phase = phase;
    }

    static FlowingFluid source(FabricFraction phase) {
        if (phase.fraction.isGas()) {
            var properties = new BCFluid.Properties(() -> phase.block,
                    ResourceKey.create(Registries.ITEM, FabricBitumenPlatform.id(phase.id + "_bucket")))
                    .density(phase.fraction.density).heat(0).tickDelay(phase.fraction.tickDelay)
                    .flammable(true);
            return new BCFluid(properties).setColour(phase.fraction.fogColor, phase.fraction.fogColor);
        }
        return new FabricFractionFluid(phase);
    }

    // Since 26.4, flowing and still states are encoded by one registered fluid.
    static FlowingFluid registerFlowing(FabricFraction phase) { return phase.source; }

    @Override protected boolean canConvertToSource(ServerLevel level) { return false; }
    @Override public int getTickDelay(LevelReader level) { return phase.fraction.tickDelay; }
    @Override protected int getSlopeFindDistance(LevelReader level) { return phase.fraction.slopeDistance; }
    @Override protected int getDropOff(LevelReader level) { return phase.fraction.levelDrop; }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState replacement, Direction direction) {
        return direction == Direction.DOWN && !replacement.is(this);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return phase.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
