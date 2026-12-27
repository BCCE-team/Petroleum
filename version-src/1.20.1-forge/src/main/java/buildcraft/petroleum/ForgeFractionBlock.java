package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

final class ForgeFractionBlock {
    private ForgeFractionBlock() {}

    static BlockBehaviour.Properties properties(PetroleumFraction fraction) {
        return BlockBehaviour.Properties.of().mapColor(FractionMapColor.of(fraction)).replaceable()
            .speedFactor(fraction.isGas() ? 1.0F : LiquidSurfaceSpeed.NEUTRAL)
            .noCollission().strength(100.0F).noLootTable().liquid().pushReaction(PushReaction.DESTROY);
    }
}
