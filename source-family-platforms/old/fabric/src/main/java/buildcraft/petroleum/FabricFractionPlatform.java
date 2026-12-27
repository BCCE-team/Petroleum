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

final class FabricFractionPlatform {
    private FabricFractionPlatform() {}

    static LiquidBlock block(FlowingFluid fluid, PetroleumFraction fraction) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .mapColor(FractionMapColor.of(fraction)).replaceable().noCollission().strength(100.0F).noLootTable().liquid();
        if (fraction.isGas()) {
            properties.pushReaction(Blocks.WATER.defaultBlockState().getPistonPushReaction());
            return new BCLiquidBlock(fluid, properties, false, 100, 250) {
                @Override public String getDescriptionId() { return "fluid_type." + Petroleum.ID + "." + fraction.id; }
            };
        }
        return new LiquidBlock(fluid, properties.speedFactor(LiquidSurfaceSpeed.NEUTRAL)) {
            @Override
            public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                FractionMotion.contact(level, entity, fraction);
                if (fraction.feedsFire && entity.isOnFire() && !level.isClientSide()) {
                    entity.lavaHurt();
                }
            }
        };
    }
}
