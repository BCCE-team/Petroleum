package buildcraft.petroleum;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

/** Common base for protected multiblock machines on the legacy material API. */
public abstract class ProtectedMultiblockBlock extends Block implements ProtectedMultiblockPart {
    protected ProtectedMultiblockBlock(BlockBehaviour.Properties properties) {
        super(properties.noLootTable().strength(-1.0F, 3600000.0F));
    }

    @Override public PushReaction getPistonPushReaction(BlockState state) {
        return PushReaction.BLOCK;
    }
}
