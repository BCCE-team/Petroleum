package buildcraft.petroleum;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Resolve once by registry ID on versions that group copper block variants. */
final class DistillerCopperBlock {
    private static final Block VALUE=resolve();
    private DistillerCopperBlock(){}
    static Block value(){return VALUE;}
    private static Block resolve(){
        for(Block block:BuiltInRegistries.BLOCK)
            if("minecraft:copper_block".equals(BuiltInRegistries.BLOCK.getKey(block).toString()))return block;
        throw new IllegalStateException("Vanilla copper block is missing");
    }
}
