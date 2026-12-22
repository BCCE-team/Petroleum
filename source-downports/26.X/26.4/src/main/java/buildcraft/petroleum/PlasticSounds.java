package buildcraft.petroleum;

import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class PlasticSounds {
    private PlasticSounds() {}

    static void configure(BlockBehaviour.Properties props, PlasticBlocks.Material material) {
        props.sound(switch (material) {
            case TRANSPARENT, CORRUGATED -> BlockSoundSets.GLASS;
            case LIGHTWEIGHT -> BlockSoundSets.WOOD;
            case STRONG, OBSIDIAN -> BlockSoundSets.STONE;
        });
    }
}
