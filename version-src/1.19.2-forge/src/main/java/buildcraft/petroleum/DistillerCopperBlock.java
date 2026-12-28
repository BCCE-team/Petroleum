package buildcraft.petroleum;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** 1.19.2 has no BuiltInRegistries; copper is a direct vanilla block constant. */
final class DistillerCopperBlock {
    private DistillerCopperBlock(){}
    static Block value(){return Blocks.COPPER_BLOCK;}
}
