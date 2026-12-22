package buildcraft.petroleum;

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

final class FabricBitumenFluid extends FlowingFluid {
    private final FabricBitumen phase;

    private FabricBitumenFluid(FabricBitumen phase) {
        super(Properties.of()
                .bucketItem(ResourceKey.create(Registries.ITEM, FabricBitumenPlatform.id(phase.id + "_bucket")))
                .soundEvent(SoundEvents.BUCKET_FILL)
                .explosionResistance(100.0F).drag(0.65F));
        this.phase = phase;
    }

    static FlowingFluid source(FabricBitumen phase) { return new FabricBitumenFluid(phase); }

    // Since 26.4, flowing and still states are encoded by one registered fluid.
    static FlowingFluid registerFlowing(FabricBitumen phase) { return phase.source; }

    @Override protected boolean canConvertToSource(ServerLevel level) { return false; }
    @Override public int getTickDelay(LevelReader level) { return Bitumen.TICK_DELAY; }
    @Override protected int getSlopeFindDistance(LevelReader level) { return Bitumen.SLOPE_DISTANCE; }
    @Override protected int getDropOff(LevelReader level) { return Bitumen.LEVEL_DROP; }

    @Override
    protected boolean canBeReplacedWith(FluidState state, BlockGetter level, BlockPos pos, FluidState replacement, Direction direction) {
        return direction == Direction.DOWN && !replacement.is(this);
    }

    @Override
    protected BlockState createLegacyBlock(FluidState state) {
        return phase.block.defaultBlockState().setValue(LiquidBlock.LEVEL, getLegacyLevel(state));
    }
}
