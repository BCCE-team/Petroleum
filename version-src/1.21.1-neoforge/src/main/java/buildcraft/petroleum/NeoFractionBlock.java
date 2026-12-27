package buildcraft.petroleum;

import buildcraft.energy.fluid.BCLiquidBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

final class NeoFractionBlock extends LiquidBlock {
    private final PetroleumFraction fraction;

    static LiquidBlock create(FlowingFluid fluid, BlockBehaviour.Properties properties, PetroleumFraction fraction) {
        if (fraction.isGas()) {
            properties.pushReaction(Blocks.WATER.defaultBlockState().getPistonPushReaction());
            return new BCLiquidBlock(fluid, properties.mapColor(FractionMapColor.of(fraction)).replaceable()
                .noCollission().strength(100F).noLootTable().liquid(), false, 100, 250) {
                    @Override public String getDescriptionId() { return "fluid_type." + Petroleum.ID + "." + fraction.id; }
                };
        }
        return new NeoFractionBlock(fluid, properties, fraction);
    }

    NeoFractionBlock(FlowingFluid fluid, BlockBehaviour.Properties properties, PetroleumFraction fraction) {
        super(fluid, properties.speedFactor(LiquidSurfaceSpeed.NEUTRAL).mapColor(FractionMapColor.of(fraction)).replaceable()
                .noCollission().strength(100F).noLootTable().liquid());
        this.fraction = fraction;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        FractionMotion.contact(level, entity, fraction);
        if (fraction.feedsFire && entity.isOnFire() && !level.isClientSide()) {
            entity.lavaHurt();
        }
    }
}
