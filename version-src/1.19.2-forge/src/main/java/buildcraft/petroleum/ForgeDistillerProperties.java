package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;

final class ForgeDistillerProperties {
    private ForgeDistillerProperties() {}
    static BlockBehaviour.Properties create() { return BlockBehaviour.Properties.of(Material.METAL); }
}
