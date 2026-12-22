package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class PlasticBlocks {
    enum Material {
        TRANSPARENT("transparent_plastic", true), CORRUGATED("corrugated_transparent_plastic", true),
        LIGHTWEIGHT("lightweight_plastic", false), STRONG("strong_plastic", false), OBSIDIAN("obsidian_plastic", false);

        final String id;
        final boolean transparent;

        Material(String id, boolean transparent) {
            this.id = id;
            this.transparent = transparent;
        }

        void configure(BlockBehaviour.Properties props) {
            PlasticSounds.configure(props, this);
            switch (this) {
                case TRANSPARENT, CORRUGATED -> props.strength(0.3F).noOcclusion()
                        .isValidSpawn((state, level, pos, entity) -> false)
                        .isRedstoneConductor((state, level, pos) -> false)
                        .isSuffocating((state, level, pos) -> false)
                        .isViewBlocking(PlasticBlocks::neverBlocksView);
                case LIGHTWEIGHT -> props.strength(2F, 3F);
                case STRONG -> props.strength(1.5F, 6F).requiresCorrectToolForDrops();
                case OBSIDIAN -> props.strength(50F, 1200F).requiresCorrectToolForDrops();
            }
        }
    }

    enum Shape {
        BLOCK(""), SLAB("_slab"), STAIRS("_stairs"), PANE("_pane");

        final String suffix;

        Shape(String suffix) {
            this.suffix = suffix;
        }
    }

    record Variant(Material material, Shape shape, DyeColor color) {
        String id() {
            return (color == null ? "" : color.getName() + "_") + material.id + shape.suffix;
        }

        Block create(BlockBehaviour.Properties props) {
            material.configure(props);
            Block block = switch (shape) {
                case BLOCK -> material.transparent ? new PlasticGlass(props) : new Block(props);
                case SLAB -> material.transparent ? new GlassSlab(props) : new SlabBlock(props);
                case STAIRS -> new Stairs(blocks.get(new Variant(material, Shape.BLOCK, color)), props);
                case PANE -> new PlasticPane(props);
            };
            blocks.put(this, block);
            variants.put(block, this);
            return block;
        }
    }

    private static final Map<Variant, Block> blocks = new HashMap<>();
    private static final Map<Block, Variant> variants = new HashMap<>();
    static final List<Variant> ALL = buildVariants();

    private PlasticBlocks() {}

    private static boolean neverBlocksView(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private static boolean neverBlocksView(BlockState state, BlockGetter level, BlockPos pos, AABB viewingShape) {
        return false;
    }

    private static List<Variant> buildVariants() {
        List<Variant> result = new ArrayList<>();
        for (Material material : Material.values()) {
            for (Shape shape : Shape.values()) {
                if (shape == Shape.PANE && !material.transparent) continue;
                result.add(new Variant(material, shape, null));
                for (DyeColor color : DyeColor.values()) result.add(new Variant(material, shape, color));
            }
        }
        return List.copyOf(result);
    }

    static Variant variant(Block block) {
        return variants.get(block);
    }

    static Block recolor(Variant variant, DyeColor color) {
        return blocks.get(new Variant(variant.material(), variant.shape(), color));
    }

    static void forEachTransparent(java.util.function.Consumer<Block> action) {
        for (Variant variant : ALL) {
            if (variant.material().transparent) action.accept(blocks.get(variant));
        }
    }

    static boolean hasCoveredFace(BlockState state, BlockState neighbor, Direction direction) {
        Variant current = variant(state.getBlock());
        Variant adjacent = variant(neighbor.getBlock());
        if (current == null || !current.material().transparent || adjacent == null || !adjacent.material().transparent) {
            return false;
        }
        VoxelShape face = faceShape(state, direction);
        VoxelShape cover = faceShape(neighbor, direction.getOpposite());
        return !face.isEmpty() && !Shapes.joinIsNotEmpty(face, cover, BooleanOp.ONLY_FIRST);
    }

    private static VoxelShape faceShape(BlockState state, Direction direction) {
        return state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).getFaceShape(direction);
    }

    private static final class GlassSlab extends SlabBlock {
        GlassSlab(Properties props) {
            super(props);
        }

        @Override
        public boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
            return hasCoveredFace(state, neighbor, direction);
        }
    }

    private static final class Stairs extends StairBlock {
        Stairs(Block block, Properties props) {
            super(block.defaultBlockState(), props);
        }

        @Override
        public boolean skipRendering(BlockState state, BlockState neighbor, Direction direction) {
            return hasCoveredFace(state, neighbor, direction);
        }
    }

}
