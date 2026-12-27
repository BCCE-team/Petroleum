package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

final class ForgeBitumenBlock {
    private ForgeBitumenBlock() {}

    static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().speedFactor(LiquidSurfaceSpeed.NEUTRAL).mapColor(MapColor.COLOR_BLACK).replaceable()
            .noCollission().strength(100.0F).noLootTable().liquid().pushReaction(PushReaction.DESTROY);
    }
}
