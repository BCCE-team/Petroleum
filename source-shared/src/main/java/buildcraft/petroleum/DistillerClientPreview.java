package buildcraft.petroleum;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Client-only target and progress. Chunk render workers read an immutable snapshot, never the level. */
public final class DistillerClientPreview {
    private static final int HOLD_TICKS = 100;
    private static volatile Preview preview;
    private static Object world;
    private static BlockPos heldOrigin;
    private static Direction heldFacing;
    private static MachineLayout heldLayout;
    private static InteractionHand heldHand;
    private static int heldTicks;
    private static boolean sentHold;
    private static boolean heldDismantle;
    private static boolean waitRelease;

    private record Preview(BlockPos origin, Direction facing, MachineLayout layout, float progress, boolean dismantle) {}
    private DistillerClientPreview() {}

    public static BlockPos origin() { Preview p = preview; return p == null || p.dismantle() ? null : p.origin(); }
    public static Direction facing() { Preview p = preview; return p == null ? Direction.NORTH : p.facing(); }
    static MachineLayout layout() { Preview p=preview; return p==null?MachineLayout.DISTILLER:p.layout(); }
    static int width() { Preview p=preview; return p==null?4:p.layout().worldWidth(p.facing()); }
    static int depth() { Preview p=preview; return p==null?4:p.layout().worldDepth(p.facing()); }
    public static float progress() { Preview p = preview; return p == null ? 0.0F : p.progress(); }

    /** Position-only query for preview renderers. Chunk concealment also checks the material. */
    public static boolean hides(BlockPos pos) {
        Preview p = preview;
        return p != null && !p.dismantle() && contains(p, pos);
    }

    public static boolean hides(BlockPos pos,BlockState state) {
        Preview p=preview;
        return p!=null&&!p.dismantle()&&state.is(DistillerConstruction.constructionBlock(p.layout()))&&contains(p,pos);
    }

    /** Cancel only the target's vanilla single-block outline, not another block's outline. */
    public static boolean suppressBlockOutline(BlockPos pos) {
        Preview p = preview;
        return p != null && contains(p, pos);
    }

    private static boolean contains(Preview p, BlockPos pos) {
        return p.layout().contains(p.origin(),pos,p.facing());
    }

    private static void resetHold(boolean notify) {
        if (sentHold && notify) DistillerHoldClientNetwork.send(new DistillerHoldRequest(false, 0L, (byte) 0, (byte) 0));
        sentHold = false;
        heldOrigin = null;
        heldFacing = null;
        heldLayout = null;
        heldHand = null;
        heldTicks = 0;
    }

    /** Called once per client tick, not once per render frame. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            resetHold(false);
            waitRelease = false;
            preview = null;
            world = mc.level;
        }
        if (!mc.options.keyUse.isDown()) waitRelease = false;
        // A successful world transition must never automatically start the inverse operation.
        if (heldOrigin != null && mc.level != null && mc.level.hasChunkAt(heldOrigin)) {
            BlockState transitioned = mc.level.getBlockState(heldOrigin);
            if (heldDismantle ? (transitioned.is(Blocks.IRON_BLOCK)||heldLayout==MachineLayout.PRESS&&transitioned.is(DistillerConstruction.constructionBlock(MachineLayout.PRESS))) : transitioned.getBlock() instanceof AtmosphericDistillerBlock) {
                waitRelease = mc.options.keyUse.isDown();
                resetHold(true);
            }
        }
        if (mc.level == null || mc.player == null || mc.player.isSpectator() || !mc.mouseHandler.isMouseGrabbed()
                || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            resetHold(mc.level != null && mc.player != null);
            preview = null;
            return;
        }
        InteractionHand hand = DistillerWrench.matches(mc.player.getMainHandItem()) ? InteractionHand.MAIN_HAND
                : DistillerWrench.matches(mc.player.getOffhandItem()) ? InteractionHand.OFF_HAND : null;
        if (hand == null) { resetHold(true); preview = null; return; }
        // Re-evaluate the exact pattern, including chunk availability and ambiguity, while looking at it.
        BlockPos clicked = hit.getBlockPos();
        BlockState target = mc.level.getBlockState(clicked);
        boolean dismantle = target.getBlock() instanceof AtmosphericDistillerBlock;
        final DistillerConstruction.Selection selected;
        if (dismantle) {
            if (!mc.player.isShiftKeyDown()) { resetHold(true); preview=null; return; }
            selected=DistillerConstruction.formedTarget(clicked,target);
            if(selected==null||!DistillerConstruction.machinePattern(mc.level,selected)) { resetHold(true);preview=null;return; }
        } else {
            selected=DistillerConstruction.findIronTarget(mc.level,clicked,mc.player.getDirection().getOpposite());
        }
        if(selected==null) {resetHold(true);preview=null;return;}
        BlockPos origin=selected.origin();
        Direction facing=selected.facing();
        MachineLayout layout=selected.layout();
        if (!mc.options.keyUse.isDown() || waitRelease) {
            resetHold(true);
        } else {
            if (!origin.equals(heldOrigin) || facing != heldFacing || hand != heldHand || layout != heldLayout || dismantle != heldDismantle) {
                resetHold(true);
                heldOrigin = origin;
                heldFacing = facing;
                heldLayout = layout;
                heldHand = hand;
                heldDismantle = dismantle;
            }
            heldTicks = Math.min(HOLD_TICKS + 2, heldTicks + 1);
            // No client-provided duration. Heartbeats use the actual aiming position; the server checks its own raycast and clock.
            if (!sentHold || (heldTicks & 1) == 1 || heldTicks >= HOLD_TICKS) {
                DistillerHoldClientNetwork.send(new DistillerHoldRequest(true, clicked.asLong(), (byte) hand.ordinal(), (byte) hit.getDirection().ordinal()));
                sentHold = true;
            }
        }
        preview = new Preview(origin, facing, layout, Math.min(1.0F, heldTicks / (float) HOLD_TICKS), dismantle);
    }
}
