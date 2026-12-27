package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;

final class ForgeBitumenBlock {
    private ForgeBitumenBlock() {}

    static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of(Material.WATER, MaterialColor.COLOR_BLACK)
            .speedFactor(LiquidSurfaceSpeed.NEUTRAL)
            .noCollission().strength(100.0F).noLootTable();
    }
}
