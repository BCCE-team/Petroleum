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

/** A part of a protected industrial multiblock. Processing belongs to its energy port. */
public final class AtmosphericDistillerBlock extends ProtectedMultiblockBlock implements EntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, MachineLayout.VACUUM.count - 1);
    public static final Property<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int ENERGY_PORT_PART = 1;
    public static final int TERMINAL_PART = 17;

    private final MachineLayout layout;

    public AtmosphericDistillerBlock(BlockBehaviour.Properties properties) { this(properties, MachineLayout.DISTILLER); }

    AtmosphericDistillerBlock(BlockBehaviour.Properties properties, MachineLayout layout) {
        super(properties.noOcclusion()
                .isValidSpawn((state, level, pos, entityType) -> false)
                .lightLevel(state -> layout.isTerminalPart(state.getValue(PART)) && state.getValue(LIT) ? 8 : 0));
        registerDefaultState(stateDefinition.any().setValue(PART, 0).setValue(FACING, Direction.NORTH).setValue(LIT, false));
        this.layout = layout;
        DistillerConstruction.bind(this);
    }

    MachineLayout layout() { return layout; }

    @Override
    public boolean isSameMultiblockPart(BlockState before, BlockState after) {
        // The terminal faces are the only mutable visual states of the complete structure.
        return after.is(this) && layout.isTerminalPart(before.getValue(PART))
                && after.getValue(PART).equals(before.getValue(PART)) && before.getValue(FACING) == after.getValue(FACING);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LIT);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return layout == MachineLayout.VACUUM ? VacuumDistillerShapes.shape(state.getValue(PART),state.getValue(FACING))
                : layout == MachineLayout.PRESS ? PlasticPressShapes.shape(state.getValue(PART),state.getValue(FACING))
                : layout == MachineLayout.POLYMERIZER ? PolymerizationUnitShapes.shape(state.getValue(PART), state.getValue(FACING))
                : layout == MachineLayout.PURIFIER ? FuelPurifierShapes.shape(state.getValue(PART), state.getValue(FACING))
                : layout == MachineLayout.CRACKER ? CrackingUnitShapes.shape(state.getValue(PART), state.getValue(FACING))
                : AtmosphericDistillerShapes.shape(state.getValue(PART), state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return layout == MachineLayout.VACUUM ? VacuumDistillerShapes.shape(state.getValue(PART),state.getValue(FACING))
                : layout == MachineLayout.PRESS ? PlasticPressShapes.shape(state.getValue(PART),state.getValue(FACING))
                : layout == MachineLayout.POLYMERIZER ? PolymerizationUnitShapes.shape(state.getValue(PART), state.getValue(FACING))
                : layout == MachineLayout.PURIFIER ? FuelPurifierShapes.shape(state.getValue(PART), state.getValue(FACING))
                : layout == MachineLayout.CRACKER ? CrackingUnitShapes.shape(state.getValue(PART), state.getValue(FACING))
                : AtmosphericDistillerShapes.shape(state.getValue(PART), state.getValue(FACING));
    }

    public static boolean isPortPart(BlockState state) {
        MachineLayout kind = MachineLayout.of(state);
        if (kind == null) return false;
        int part=state.getValue(PART);
        return part == kind.energyPart || kind.fluidSide(part) != null || kind.itemSide(part)!=null || kind.itemInputSide(part)!=null;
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
        MachineLayout kind = MachineLayout.of(state);
        return kind != null && facesPort(state, side, kind.fluidSide(state.getValue(PART)));
    }

    public static boolean isItemOutput(BlockState state, Direction side) {
        MachineLayout kind=MachineLayout.of(state);
        return kind!=null && facesPort(state,side,kind.itemSide(state.getValue(PART)));
    }

    public static boolean isItemInput(BlockState state, Direction side) {
        MachineLayout kind=MachineLayout.of(state);
        return kind!=null && facesPort(state,side,kind.itemInputSide(state.getValue(PART)));
    }

    public static boolean isEnergyPort(BlockState state, Direction side) {
        MachineLayout kind = MachineLayout.of(state);
        return kind != null && state.getValue(PART) == kind.energyPart && facesPort(state, side, kind.energySide());
    }

    /** Alias retained for existing fluid-only loader handlers. */
    public static boolean isPort(BlockState state, Direction side) {
        return isFluidPort(state, side);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!(level instanceof ServerLevel) || state.getValue(PART) != layout.energyPart) return null;
        return (world, pos, actual, entity) -> {
            if (world instanceof ServerLevel server && entity instanceof AtmosphericDistillerPortEntity controller) {
                if(layout==MachineLayout.DISTILLER) DistillerProcessing.tick(server, pos, actual, controller);
                else if(layout==MachineLayout.CRACKER) CrackingUnitProcessing.tick(server,pos,actual,controller);
                else if(layout==MachineLayout.POLYMERIZER) PolymerizationProcessing.tick(server,pos,actual,controller);
                else if(layout==MachineLayout.PRESS) PlasticPressProcessing.tick(server,pos,actual,controller);
                else if(layout==MachineLayout.PURIFIER) FuelPurifierProcessing.tick(server,pos,actual,controller);
                else if(layout==MachineLayout.VACUUM) VacuumDistillerProcessing.tick(server,pos,actual,controller);
            }
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return isPortPart(state) ? AtmosphericDistillerPortEntity.create(pos, state) : null;
    }
}
