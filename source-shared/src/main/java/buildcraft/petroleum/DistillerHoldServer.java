package buildcraft.petroleum;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Server-authoritative construction. Only validated, continuing heartbeats reach the atomic commit. */
public final class DistillerHoldServer {
    public static final int REQUIRED_TICKS = DistillerHoldTimer.REQUIRED_TICKS;
    public static final int MAX_HEARTBEAT_GAP = DistillerHoldTimer.MAX_HEARTBEAT_GAP;

    private record Target(ServerPlayer player, ServerLevel level, BlockPos origin, Direction facing, InteractionHand hand, boolean dismantle) {}
    private static final Map<UUID, DistillerHoldTimer.State<Target>> HOLDS = new HashMap<>();
    /** Once an action succeeds, queued heartbeats cannot start its inverse until release or timeout. */
    private record Completed(MinecraftServer server, ServerPlayer player, long lastHeartbeat) {}
    private static final Map<UUID, Completed> COMPLETED = new HashMap<>();
    private static final InteractionHand[] HANDS = InteractionHand.values();
    private static final Direction[] FACES = Direction.values();

    private DistillerHoldServer() {}

    /** Called on the logical server thread, not from a network IO callback. */
    public static void receive(ServerPlayer player, DistillerHoldRequest request) {
        if (player == null) return;
        UUID id = player.getUUID();
        if (!request.holding()) { HOLDS.remove(id); COMPLETED.remove(id); return; }
        int handIndex = request.hand(), faceIndex = request.face();
        if (handIndex < 0 || handIndex >= HANDS.length || faceIndex < 0 || faceIndex >= FACES.length) {
            HOLDS.remove(id);
            return;
        }
        final InteractionHand hand = HANDS[handIndex];
        if (!usable(player, hand)) { HOLDS.remove(id); return; }
        ServerLevel level = DistillerHoldAccess.level(player);
        if (level == null) { HOLDS.remove(id); return; }
        long now = level.getServer().getTickCount();
        Completed finished = COMPLETED.get(id);
        if (finished != null) {
            if (finished.player() == player && finished.server() == level.getServer()
                    && now >= finished.lastHeartbeat() && now - finished.lastHeartbeat() <= MAX_HEARTBEAT_GAP) {
                COMPLETED.put(id, new Completed(finished.server(), player, now));
                return;
            }
            COMPLETED.remove(id);
        }
        BlockPos claimed = BlockPos.of(request.packedPos());
        DistillerHoldTimer.State<Target> previous = HOLDS.get(id);
        if (previous != null && previous.lastHeartbeat() == now) {
            Target previousTarget = previous.target();
            // Repeated packets in this very tick cannot advance time. Avoid repeated costly pattern scans.
            if (previousTarget.player() == player && previousTarget.level() == level && previousTarget.hand() == hand
                    && (previousTarget.dismantle() ? player.isShiftKeyDown() : previousTarget.facing() == player.getDirection().getOpposite())
                    && inside(previousTarget.origin(), claimed)) return;
            HOLDS.remove(id);
        }
        BlockHitResult hit = loadedRaycast(level, player);
        if (hit == null) { HOLDS.remove(id); return; }

        // The server raycast, not the packet's position or face, defines the construction target.
        BlockState hitState = level.getBlockState(hit.getBlockPos());
        boolean dismantle = hitState.getBlock() instanceof AtmosphericDistillerBlock;
        final BlockPos origin;
        final Direction facing;
        if (dismantle) {
            if (!player.isShiftKeyDown()) { HOLDS.remove(id); return; }
            facing = hitState.getValue(AtmosphericDistillerBlock.FACING);
            origin = DistillerConstruction.originOf(hit.getBlockPos(), hitState.getValue(AtmosphericDistillerBlock.PART), facing);
            if (!DistillerConstruction.machinePattern(level, origin, facing)
                    || !DistillerConstruction.emptyTanks(level, origin, facing)) {
                HOLDS.remove(id);
                return;
            }
        } else {
            facing = player.getDirection().getOpposite();
            origin = DistillerConstruction.findUniqueIronOrigin(level, hit.getBlockPos());
        }
        if (origin == null || !inside(origin, claimed)) {
            HOLDS.remove(id);
            return;
        }
        if (!level.mayInteract(player, hit.getBlockPos())
                || !player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), player.getItemInHand(hand))) {
            HOLDS.remove(id);
            return;
        }
        Target target = new Target(player, level, origin, facing, hand, dismantle);
        DistillerHoldTimer.State<Target> current = DistillerHoldTimer.update(HOLDS.get(id), target, now, true);
        if (current.complete(now)) {
            HOLDS.remove(id);
            boolean success = dismantle
                    ? DistillerConstruction.finishHeldDismantle(level, player, hit.getBlockPos(), hand, hit.getDirection(), origin, facing)
                    : DistillerConstruction.finishHeldFormation(level, player, hit.getBlockPos(), hand, hit.getDirection(), origin, facing);
            if (success) COMPLETED.put(id, new Completed(level.getServer(), player, now));
        } else {
            HOLDS.put(id, current);
        }
    }

    /** Tick cleanup also cancels interrupted gaze/hand or missing material between heartbeats. */
    public static void tick(MinecraftServer server) {
        long now = server.getTickCount();
        COMPLETED.entrySet().removeIf(entry -> {
            Completed finished = entry.getValue();
            return finished.server() != server || server.getPlayerList().getPlayer(entry.getKey()) != finished.player()
                    || now < finished.lastHeartbeat() || now - finished.lastHeartbeat() > MAX_HEARTBEAT_GAP;
        });
        Iterator<Map.Entry<UUID, DistillerHoldTimer.State<Target>>> it = HOLDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, DistillerHoldTimer.State<Target>> entry = it.next();
            DistillerHoldTimer.State<Target> state = entry.getValue();
            Target target = state.target();
            ServerPlayer player = target.player();
            if (target.level().getServer() != server || state.expired(now)
                    || server.getPlayerList().getPlayer(entry.getKey()) != player
                    || DistillerHoldAccess.level(player) != target.level()
                    || !usable(player, target.hand())
                    || (target.dismantle() ? !player.isShiftKeyDown() : player.getDirection().getOpposite() != target.facing())) {
                it.remove();
                continue;
            }
            BlockHitResult hit = loadedRaycast(target.level(), player);
            if (hit == null || !inside(target.origin(), hit.getBlockPos())) { it.remove(); continue; }
            boolean valid = target.dismantle()
                    ? DistillerConstruction.machinePattern(target.level(), target.origin(), target.facing())
                      && DistillerConstruction.emptyTanks(target.level(), target.origin(), target.facing())
                    : target.level().getBlockState(hit.getBlockPos()).is(Blocks.IRON_BLOCK)
                      && DistillerConstruction.ironPattern(target.level(), target.origin());
            if (!valid) it.remove();
        }
    }

    private static boolean usable(ServerPlayer player, InteractionHand hand) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && DistillerWrench.matches(player.getItemInHand(hand));
    }

    private static boolean inside(BlockPos origin, BlockPos pos) {
        int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
        return x >= 0 && x < DistillerConstruction.WIDTH && y >= 0 && y < DistillerConstruction.HEIGHT
                && z >= 0 && z < DistillerConstruction.DEPTH;
    }

    /** Avoid any raycast or pattern query that might load an adjacent chunk. */
    private static BlockHitResult loadedRaycast(ServerLevel level, ServerPlayer player) {
        double reach = DistillerHoldAccess.reach(player);
        if (!Double.isFinite(reach) || reach <= 0.0) return null;
        reach = Math.min(reach, 64.0); // bounded even with unusual modded reach attributes
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        if (!finite(eye) || !finite(end)) return null;
        int minX = Math.floorDiv((int) Math.floor(Math.min(eye.x, end.x) - 1.0e-6), 16);
        int maxX = Math.floorDiv((int) Math.floor(Math.max(eye.x, end.x) + 1.0e-6), 16);
        int minZ = Math.floorDiv((int) Math.floor(Math.min(eye.z, end.z) - 1.0e-6), 16);
        int maxZ = Math.floorDiv((int) Math.floor(Math.max(eye.z, end.z) + 1.0e-6), 16);
        for (int cx = minX; cx <= maxX; cx++) for (int cz = minZ; cz <= maxZ; cz++) {
            if (!level.hasChunkAt(new BlockPos(cx * 16, (int) Math.floor(eye.y), cz * 16))) return null;
        }
        HitResult result = player.pick(reach, 1.0F, false);
        if (!(result instanceof BlockHitResult) || result.getType() != HitResult.Type.BLOCK) return null;
        BlockHitResult hit = (BlockHitResult) result;
        // The hit itself must be in a present chunk and inside the true interaction range.
        if (!level.hasChunkAt(hit.getBlockPos()) || result.getLocation().distanceToSqr(eye) > reach * reach + 1.0e-5) return null;
        return hit;
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }
}
