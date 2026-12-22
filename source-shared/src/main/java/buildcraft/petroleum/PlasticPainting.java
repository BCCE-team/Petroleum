package buildcraft.petroleum;

import buildcraft.api.v2.block.PaintContext;
import buildcraft.api.v2.block.PaintResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

final class PlasticPainting {
    private PlasticPainting() {}

    static PaintResult paint(PaintContext context) {
        BlockState state = context.state();
        var variant = PlasticBlocks.variant(state.getBlock());
        if (variant == null) return PaintResult.PASS;
        if (variant.color() == context.color()) return PaintResult.FAILED;
        var painted = PlasticBlocks.recolor(variant, context.color());
        if (painted == null) return PaintResult.FAILED;
        if (context.mode().isSimulation()) return PaintResult.PAINTED;
        BlockState target = painted.defaultBlockState();
        for (Property<?> property : state.getProperties()) target = copy(target, state, property);
        if (painted instanceof PlasticGlass) target = PlasticGlass.refresh(target, context.level(), context.pos());
        if (painted instanceof PlasticPane) target = PlasticPane.refresh(target, context.level(), context.pos());
        return context.level().setBlockAndUpdate(context.pos(), target) ? PaintResult.PAINTED : PaintResult.FAILED;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState target, BlockState source, Property<T> property) {
        return target.hasProperty(property) ? target.setValue(property, source.getValue(property)) : target;
    }
}
