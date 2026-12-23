package buildcraft.petroleum;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Common base for future protected multiblock machines. */
public abstract class ProtectedMultiblockBlock extends Block implements ProtectedMultiblockPart {
    protected ProtectedMultiblockBlock(BlockBehaviour.Properties properties) {
        super(properties.pushReaction(PushReaction.IMMOVEABLE).noLootTable().strength(-1.0F, 3600000.0F));
    }
}
