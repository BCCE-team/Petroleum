package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;

final class NeoBitumenBlock extends LiquidBlock {
    private final boolean searing;

    NeoBitumenBlock(FlowingFluid fluid, BlockBehaviour.Properties properties, boolean searing) {
        super(fluid, properties.speedFactor(LiquidSurfaceSpeed.NEUTRAL).mapColor(MapColor.COLOR_BLACK).replaceable()
                .noCollission().strength(100F).noLootTable().liquid());
        this.searing = searing;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, Bitumen.CONTACT_DRAG);
        if (searing) {
            entity.lavaHurt();
        }
    }
}
