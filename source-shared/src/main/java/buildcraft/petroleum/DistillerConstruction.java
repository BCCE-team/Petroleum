package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Server-authoritative assembly and dismantling of the atmospheric distiller. */
public final class DistillerConstruction {
    public static final int WIDTH = 4;
    public static final int DEPTH = 4;
    public static final int HEIGHT = 8;
    public static final int PART_COUNT = WIDTH * DEPTH * HEIGHT;
    private static final Logger LOG = Logger.getLogger(DistillerConstruction.class.getName());
    // Avoid reentrant hooks while replacing the complete pattern. Every interaction is on the world thread.
    private static final ThreadLocal<Boolean> FORMING = ThreadLocal.withInitial(() -> false);
    private static final int QUIET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private static AtmosphericDistillerBlock distiller;

    private DistillerConstruction() {}

    static void bind(AtmosphericDistillerBlock block) { distiller = block; }

    static int turns(Direction facing) {
        switch (facing) {
            case NORTH: return 0;
            case EAST: return 1;
            case SOUTH: return 2;
            case WEST: return 3;
            default: throw new IllegalArgumentException("Horizontal facing required: " + facing);
        }
    }

    /** Position of a canonical model part, rotated inside the same 4x4 footprint. */
    public static BlockPos rotatedOffset(int part, Direction facing) {
        int x = part % WIDTH;
        int y = part / (WIDTH * DEPTH);
        int z = (part / WIDTH) % DEPTH;
        for (int i = 0; i < turns(facing); i++) {
            int oldX = x;
            x = WIDTH - 1 - z;
            z = oldX;
        }
        return new BlockPos(x, y, z);
    }

    /** Origin is always the lower northwest cell of the occupied world footprint. */
    public static BlockPos originOf(BlockPos pos, int part, Direction facing) {
        BlockPos offset = rotatedOffset(part, facing);
        return pos.offset(-offset.getX(), -offset.getY(), -offset.getZ());
    }

    private static boolean ready(Level level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return false;
        return !(level instanceof ServerLevel) || ((ServerLevel) level).getWorldBorder().isWithinBounds(pos);
    }

    private static boolean permitted(Level level, Player player, BlockPos pos, Direction face, ItemStack stack) {
        return ready(level, pos) && level.mayInteract(player, pos) && player.mayUseItemAt(pos, face, stack);
    }

    private static boolean iron(Level level, BlockPos pos) {
        return ready(level, pos) && level.getBlockState(pos).is(Blocks.IRON_BLOCK);
    }

    static boolean ironPattern(Level level, BlockPos origin) {
        // Test the corners before the full volume. An incomplete candidate rarely needs all 128 checks.
        for (int x : new int[]{0, WIDTH - 1}) for (int y : new int[]{0, HEIGHT - 1}) for (int z : new int[]{0, DEPTH - 1}) {
            if (!iron(level, origin.offset(x, y, z))) return false;
        }
        for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < DEPTH; z++) for (int x = 0; x < WIDTH; x++) {
            if (!iron(level, origin.offset(x, y, z))) return false;
        }
        return true;
    }

    /** A larger pile that contains several overlapping possible columns is deliberately ambiguous. */
    public static BlockPos findUniqueIronOrigin(Level level, BlockPos clicked) {
        if (!iron(level, clicked)) return null;
        BlockPos found = null;
        for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < DEPTH; z++) for (int x = 0; x < WIDTH; x++) {
            BlockPos origin = clicked.offset(-x, -y, -z);
            if (!ironPattern(level, origin)) continue;
            if (found != null) return null;
            found = origin;
        }
        return found;
    }

    private static BlockState partState(int part, Direction facing) {
        return distiller.defaultBlockState().setValue(AtmosphericDistillerBlock.PART, part)
                .setValue(AtmosphericDistillerBlock.FACING, facing).setValue(AtmosphericDistillerBlock.LIT, false);
    }

    /** Update the visual terminal only on a complete, intact server-side machine. No processing is performed here. */
    public static boolean setTerminalLit(Level level, BlockPos anyMachinePart, boolean lit) {
        if (distiller == null || level.isClientSide() || FORMING.get() || !ready(level, anyMachinePart)) return false;
        BlockState clicked = level.getBlockState(anyMachinePart);
        if (!clicked.is(distiller)) return false;
        Direction facing = clicked.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin = originOf(anyMachinePart, clicked.getValue(AtmosphericDistillerBlock.PART), facing);
        BlockPos terminal = origin.offset(rotatedOffset(AtmosphericDistillerBlock.TERMINAL_PART, facing));
        for (int part = 0; part < PART_COUNT; part++) {
            BlockPos pos = origin.offset(rotatedOffset(part, facing));
            if (!ready(level, pos)) return false;
            BlockState actual = level.getBlockState(pos);
            if (!actual.is(distiller)) return false;
            BlockState expected = partState(part, facing);
            if (part == AtmosphericDistillerBlock.TERMINAL_PART) expected = expected.setValue(AtmosphericDistillerBlock.LIT,
                    actual.getValue(AtmosphericDistillerBlock.LIT));
            if (!actual.equals(expected)) return false;
        }
        BlockState before = level.getBlockState(terminal);
        BlockState after = before.setValue(AtmosphericDistillerBlock.LIT, lit);
        if (before.equals(after)) return true;
        level.setBlock(terminal, after, Block.UPDATE_CLIENTS);
        return level.getBlockState(terminal).equals(after);
    }

    private record Change(BlockPos pos, BlockState before, BlockState after) {}

    /** Exact formed structure, including an independently lit terminal. */
    public static boolean machinePattern(Level level, BlockPos origin, Direction facing) {
        if (distiller == null) return false;
        for (int part = 0; part < PART_COUNT; part++) {
            BlockPos pos = origin.offset(rotatedOffset(part, facing));
            if (!ready(level, pos)) return false;
            BlockState actual = level.getBlockState(pos);
            if (!actual.is(distiller)) return false;
            BlockState expected = partState(part, facing);
            if (part == AtmosphericDistillerBlock.TERMINAL_PART)
                expected = expected.setValue(AtmosphericDistillerBlock.LIT, actual.getValue(AtmosphericDistillerBlock.LIT));
            if (!actual.equals(expected)) return false;
        }
        return true;
    }

    /** Inspect actual storage at every fluid port, never adjacent pipes. Missing storage fails closed. */
    static boolean emptyTanks(ServerLevel level, BlockPos origin, Direction facing) {
        for (int part = 0; part < PART_COUNT; part++) {
            BlockPos pos = origin.offset(rotatedOffset(part, facing));
            if (!ready(level, pos)) return false;
            BlockState state = level.getBlockState(pos);
            if (!state.is(distiller)) return false;
            if (!AtmosphericDistillerBlock.isPortPart(state)) continue;
            if (!(level.getBlockEntity(pos) instanceof AtmosphericDistillerPortEntity port) || port.isRemoved() || port.amount()!=0) return false;
            for (Direction side : Direction.values()) {
                if (AtmosphericDistillerBlock.isFluidPort(state, side) && !DistillerTankAccess.empty(level, pos, state, port, side)) return false;
            }
        }
        return true;
    }

    private static boolean volumeUnoccupied(ServerLevel level, BlockPos origin) {
        AABB volume = new AABB(origin.getX(), origin.getY(), origin.getZ(),
                origin.getX() + WIDTH, origin.getY() + HEIGHT, origin.getZ() + DEPTH);
        return level.getEntitiesOfClass(LivingEntity.class, volume,
                entity -> entity.isAlive() && !entity.isSpectator()).isEmpty();
    }

    /** Normal clicks only acknowledge a valid target; the two actions both require the server timer. */
    public static InteractionResult use(Level level, Player player, BlockPos clicked, InteractionHand hand, Direction clickedFace) {
        if (distiller == null || player == null || player.isSpectator() || FORMING.get()) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!ready(level, clicked)) return InteractionResult.PASS;
        if (!DistillerWrench.matches(stack)) {
            BlockState clickedState=level.getBlockState(clicked);
            if (!clickedState.is(distiller) || player.isShiftKeyDown()) return InteractionResult.PASS;
            if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
                Direction rotation=clickedState.getValue(AtmosphericDistillerBlock.FACING);
                BlockPos origin=originOf(clicked,clickedState.getValue(AtmosphericDistillerBlock.PART),rotation);
                if (!machinePattern(level,origin,rotation) || !level.mayInteract(player,clicked)) return InteractionResult.FAIL;
                DistillerMenuOpening.open(sp,origin,rotation,clicked);
            }
            return level.isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
        BlockState clickedState = level.getBlockState(clicked);
        final BlockPos origin;
        final Direction facing;
        if (clickedState.is(distiller)) {
            if (!player.isShiftKeyDown()) return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
            facing = clickedState.getValue(AtmosphericDistillerBlock.FACING);
            origin = originOf(clicked, clickedState.getValue(AtmosphericDistillerBlock.PART), facing);
            if (!machinePattern(level, origin, facing)) return InteractionResult.FAIL;
            if (level instanceof ServerLevel server && !emptyTanks(server, origin, facing)) {
                if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.buildcraftpetroleum.distiller.tanks_not_empty"), true);
                }
                return InteractionResult.FAIL;
            }
        } else {
            if (!clickedState.is(Blocks.IRON_BLOCK)) return InteractionResult.PASS;
            origin = findUniqueIronOrigin(level, clicked);
            if (origin == null) return InteractionResult.PASS;
            facing = player.getDirection().getOpposite();
        }
        if (!level.isClientSide()) {
            for (int part = 0; part < PART_COUNT; part++) {
                BlockPos pos = origin.offset(rotatedOffset(part, facing));
                if (!permitted(level, player, pos, clickedFace, stack)) return InteractionResult.FAIL;
            }
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    /** Final dismantling is atomic and refuses to discard fluid or entomb living entities. */
    static boolean finishHeldDismantle(ServerLevel level, Player player, BlockPos clicked, InteractionHand hand,
            Direction clickedFace, BlockPos origin, Direction facing) {
        if (distiller == null || player == null || player.isSpectator() || !player.isAlive() || FORMING.get()
                || !player.isShiftKeyDown() || !ready(level, clicked)) return false;
        ItemStack stack = player.getItemInHand(hand);
        BlockState target = level.getBlockState(clicked);
        if (!DistillerWrench.matches(stack) || !target.is(distiller)
                || target.getValue(AtmosphericDistillerBlock.FACING) != facing
                || !origin.equals(originOf(clicked, target.getValue(AtmosphericDistillerBlock.PART), facing))
                || !machinePattern(level, origin, facing)) return false;
        List<Change> changes = new ArrayList<>(PART_COUNT);
        for (int part = 0; part < PART_COUNT; part++) {
            BlockPos pos = origin.offset(rotatedOffset(part, facing));
            if (!permitted(level, player, pos, clickedFace, stack)) return false;
            changes.add(new Change(pos, level.getBlockState(pos), Blocks.IRON_BLOCK.defaultBlockState()));
        }
        // External permission hooks can change a tank; inspect immediately before any world edits.
        if (!machinePattern(level, origin, facing) || !emptyTanks(level, origin, facing) || !volumeUnoccupied(level, origin)) return false;
        return apply(level, changes);
    }

    /** Only the completed, validated server hold may call this assembly path. */
    static boolean finishHeldFormation(ServerLevel level, Player player, BlockPos clicked, InteractionHand hand,
            Direction clickedFace, BlockPos origin, Direction facing) {
        if (distiller == null || player == null || player.isSpectator() || !player.isAlive() || FORMING.get()) return false;
        ItemStack stack = player.getItemInHand(hand);
        if (!DistillerWrench.matches(stack) || player.getDirection().getOpposite() != facing
                || !origin.equals(findUniqueIronOrigin(level, clicked))) return false;
        List<Change> changes = new ArrayList<>(PART_COUNT);
        for (int part = 0; part < PART_COUNT; part++) {
            BlockPos pos = origin.offset(rotatedOffset(part, facing));
            BlockState before = Blocks.IRON_BLOCK.defaultBlockState();
            if (!ready(level, pos) || !level.getBlockState(pos).equals(before)
                    || !permitted(level, player, pos, clickedFace, stack)) return false;
            changes.add(new Change(pos, before, partState(part, facing)));
        }
        return apply(level, changes);
    }

    private static boolean apply(Level level, List<Change> changes) {
        FORMING.set(true);
        List<Change> applied = new ArrayList<>(PART_COUNT);
        boolean complete = false;
        try {
            // Revalidate after the permission checks, which may themselves call external hooks.
            for (Change c : changes) if (!ready(level, c.pos()) || !level.getBlockState(c.pos()).equals(c.before())) return false;
            for (Change c : changes) {
                // Record before touching the world so an exception after a successful write can still roll it back.
                applied.add(c);
                MultiblockIntegrity.replace(level, c.pos(), c.before(), c.after(), QUIET_FLAGS);
                if (!level.getBlockState(c.pos()).equals(c.after())) return false;
            }
            // The complete column is now visible to pipe/topology neighbors. No updates occur mid-assembly.
            complete = true;
            return true;
        } catch (RuntimeException ex) {
            LOG.warning("Atmospheric distiller assembly interrupted: " + ex);
            return false;
        } finally {
            if (!complete) {
                for (int i = applied.size() - 1; i >= 0; i--) {
                    Change c = applied.get(i);
                    try {
                        if (level.getBlockState(c.pos()).equals(c.after())) MultiblockIntegrity.replace(level, c.pos(), c.after(), c.before(), QUIET_FLAGS);
                    } catch (RuntimeException ex) {
                        LOG.severe("Atmospheric distiller rollback failed at " + c.pos() + ": " + ex);
                    }
                }
            }
            for (Change c : applied) {
                try { DistillerNeighborUpdates.notify(level, c.pos()); }
                catch (RuntimeException ex) { LOG.warning("Atmospheric distiller neighbor update at " + c.pos() + ": " + ex); }
            }
            FORMING.remove();
        }
    }
}
