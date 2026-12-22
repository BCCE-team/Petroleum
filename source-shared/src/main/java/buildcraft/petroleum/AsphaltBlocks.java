package buildcraft.petroleum;

import net.minecraft.world.level.block.state.BlockBehaviour;

final class AsphaltBlocks {
    static final String HOT = "hot_asphalt";
    static final String SMOOTH = "asphalt";
    static final String CRACKED = "cracked_asphalt";

    private AsphaltBlocks() {}

    static BlockBehaviour.Properties configure(String name, BlockBehaviour.Properties properties) {
        properties.strength(1.5F, 6F).requiresCorrectToolForDrops();
        if (HOT.equals(name)) {
            return properties.speedFactor(0.4F).jumpFactor(0.5F).lightLevel(state -> 3);
        }
        return properties;
    }
}
