package buildcraft.petroleum;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class PlasticSounds {
    private PlasticSounds() {}

    static void configure(BlockBehaviour.Properties props, PlasticBlocks.Material material) {
        props.sound(switch (material) {
            case TRANSPARENT, CORRUGATED -> SoundType.GLASS;
            case LIGHTWEIGHT -> SoundType.WOOD;
            case STRONG, OBSIDIAN -> SoundType.STONE;
        });
    }
}
