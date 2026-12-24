package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A part of the 4x4x8 atmospheric distiller. Only the energy port owns the processing ticker. */
public final class AtmosphericDistillerBlock extends ProtectedMultiblockBlock implements EntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, DistillerConstruction.PART_COUNT - 1);
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int ENERGY_PORT_PART = 1;
    public static final int TERMINAL_PART = 17;

    public AtmosphericDistillerBlock(BlockBehaviour.Properties properties) {
        super(properties.noOcclusion()
                .isValidSpawn((state, level, pos, entityType) -> false)
                .lightLevel(state -> state.getValue(PART) == TERMINAL_PART && state.getValue(LIT) ? 8 : 0));
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH).setValue(LIT, false));
        DistillerConstruction.bind(this);
    }

    @Override
    public boolean isSameMultiblockPart(BlockState before, BlockState after) {
        // The terminal is the only mutable visual state of the complete structure.
        return after.is(this) && before.getValue(PART) == TERMINAL_PART
                && after.getValue(PART) == TERMINAL_PART && before.getValue(FACING) == after.getValue(FACING);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AtmosphericDistillerShapes.shape(state.getValue(PART), state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AtmosphericDistillerShapes.shape(state.getValue(PART), state.getValue(FACING));
    }

    private static Direction unrotatedFluidPortSide(int part) {
        // These six IDs come from the aligned model's part/port map (x + 4*z + 16*y).
        switch (part) {
            case 8:
            case 56:
            case 88:
                return Direction.WEST;
            case 43:
            case 75:
            case 107:
                return Direction.EAST;
            default:
                return null;
        }
    }

    public static boolean isPortPart(BlockState state) {
        return state.getBlock() instanceof AtmosphericDistillerBlock
                && (state.getValue(PART) == ENERGY_PORT_PART || unrotatedFluidPortSide(state.getValue(PART)) != null);
    }

    private static boolean facesPort(BlockState state, Direction side, Direction canonicalSide) {
        if (side == null || canonicalSide == null) return false;
        Direction port = canonicalSide;
        for (int i = 0; i < DistillerConstruction.turns(state.getValue(FACING)); i++) {
            port = port.getClockWise();
        }
        return side == port;
    }

    public static boolean isFluidPort(BlockState state, Direction side) {
        return state.getBlock() instanceof AtmosphericDistillerBlock
                && facesPort(state, side, unrotatedFluidPortSide(state.getValue(PART)));
    }

    public static boolean isEnergyPort(BlockState state, Direction side) {
        return state.getBlock() instanceof AtmosphericDistillerBlock
                && state.getValue(PART) == ENERGY_PORT_PART && facesPort(state, side, Direction.NORTH);
    }

    /** Alias retained for existing fluid-only loader handlers. */
    public static boolean isPort(BlockState state, Direction side) {
        return isFluidPort(state, side);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel) || state.getValue(PART) != ENERGY_PORT_PART) return null;
        return (world, pos, actual, entity) -> {
            if (world instanceof ServerLevel server && entity instanceof AtmosphericDistillerPortEntity controller) {
                DistillerProcessing.tick(server, pos, actual, controller);
            }
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isPortPart(state) ? AtmosphericDistillerPortEntity.create(pos, state) : null;
    }
}
