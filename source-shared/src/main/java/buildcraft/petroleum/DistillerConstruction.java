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
    private static AtmosphericDistillerBlock distiller, cracker;

    record Selection(MachineLayout layout, BlockPos origin, Direction facing) {}

    private DistillerConstruction() {}

    static void bind(AtmosphericDistillerBlock block) {
        if (block.layout() == MachineLayout.CRACKER) cracker = block; else distiller = block;
    }

    private static AtmosphericDistillerBlock block(MachineLayout layout) { return layout == MachineLayout.CRACKER ? cracker : distiller; }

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
        return MachineLayout.DISTILLER.offset(part, facing);
    }

    /** Origin is always the lower northwest cell of the occupied world footprint. */
    public static BlockPos originOf(BlockPos pos, int part, Direction facing) {
        return MachineLayout.DISTILLER.originOf(pos,part,facing);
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
        return ironPattern(level,new Selection(MachineLayout.DISTILLER,origin,Direction.NORTH));
    }

    static boolean ironPattern(Level level, Selection target) {
        MachineLayout kind=target.layout(); BlockPos origin=target.origin();
        int width=kind.worldWidth(target.facing()), depth=kind.worldDepth(target.facing()), height=kind.height;
        for (int x : new int[]{0,width-1}) for (int y : new int[]{0,height-1}) for (int z : new int[]{0,depth-1})
            if (!iron(level,origin.offset(x,y,z))) return false;
        for (int y=0;y<height;y++) for (int z=0;z<depth;z++) for (int x=0;x<width;x++)
            if (!iron(level,origin.offset(x,y,z))) return false;
        return true;
    }

    private record Search(BlockPos origin,boolean ambiguous) {}

    private static Search search(Level level,BlockPos clicked,MachineLayout layout,Direction facing) {
        if (!iron(level,clicked) || block(layout)==null) return new Search(null,false);
        BlockPos found=null;
        for(int y=0;y<layout.height;y++) for(int z=0;z<layout.worldDepth(facing);z++) for(int x=0;x<layout.worldWidth(facing);x++) {
            BlockPos origin=clicked.offset(-x,-y,-z);
            if(!ironPattern(level,new Selection(layout,origin,facing))) continue;
            if(found!=null) return new Search(null,true);
            found=origin;
        }
        return new Search(found,false);
    }

    /** Prefer the complete cracker before testing the smaller distiller footprint.
     * An ambiguous larger structure must never silently turn into another machine. */
    static Selection findIronTarget(Level level,BlockPos clicked,Direction facing) {
        Search large=search(level,clicked,MachineLayout.CRACKER,facing);
        if(large.ambiguous()) return null;
        if(large.origin()!=null) return new Selection(MachineLayout.CRACKER,large.origin(),facing);
        Search small=search(level,clicked,MachineLayout.DISTILLER,facing);
        return small.ambiguous() || small.origin()==null?null:new Selection(MachineLayout.DISTILLER,small.origin(),facing);
    }

    public static BlockPos findUniqueIronOrigin(Level level, BlockPos clicked) {
        return search(level,clicked,MachineLayout.DISTILLER,Direction.NORTH).origin();
    }

    static Selection formedTarget(BlockPos clicked,BlockState state) {
        MachineLayout kind=MachineLayout.of(state);
        if(kind==null || !kind.validPart(state.getValue(AtmosphericDistillerBlock.PART))) return null;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        return new Selection(kind,kind.originOf(clicked,state.getValue(AtmosphericDistillerBlock.PART),facing),facing);
    }

    private static BlockState partState(int part, Direction facing) {
        return partState(MachineLayout.DISTILLER,part,facing);
    }
    private static BlockState partState(MachineLayout layout,int part,Direction facing) {
        return block(layout).defaultBlockState().setValue(AtmosphericDistillerBlock.PART,part)
                .setValue(AtmosphericDistillerBlock.FACING,facing).setValue(AtmosphericDistillerBlock.LIT,false);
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

    /** Exact formed structure including its independently lit distiller terminal. */
    public static boolean machinePattern(Level level, BlockPos origin, Direction facing) {
        return machinePattern(level,new Selection(MachineLayout.DISTILLER,origin,facing));
    }
    static boolean machinePattern(Level level,Selection target) {
        MachineLayout kind=target.layout(); Direction facing=target.facing();
        AtmosphericDistillerBlock expectedBlock=block(kind);
        if(expectedBlock==null) return false;
        for(int part=0;part<kind.count;part++) {
            BlockPos pos=target.origin().offset(kind.offset(part,facing));
            if(!ready(level,pos)) return false;
            BlockState actual=level.getBlockState(pos);
            if(!actual.is(expectedBlock)) return false;
            BlockState expected=partState(kind,part,facing);
            if(part==kind.terminalPart) expected=expected.setValue(AtmosphericDistillerBlock.LIT,actual.getValue(AtmosphericDistillerBlock.LIT));
            if(!actual.equals(expected)) return false;
        }
        return true;
    }

    /** Inspect actual storage at every fluid port, never adjacent pipes. Missing storage fails closed. */
    static boolean emptyTanks(ServerLevel level,BlockPos origin,Direction facing) {
        return emptyTanks(level,new Selection(MachineLayout.DISTILLER,origin,facing));
    }
    static boolean emptyTanks(ServerLevel level,Selection target) {
        MachineLayout kind=target.layout();
        for(int part=0;part<kind.count;part++) {
            BlockPos pos=target.origin().offset(kind.offset(part,target.facing()));
            if(!ready(level,pos)) return false;
            BlockState state=level.getBlockState(pos);
            if(!state.is(block(kind))) return false;
            if(!AtmosphericDistillerBlock.isPortPart(state)) continue;
            if(!(level.getBlockEntity(pos) instanceof AtmosphericDistillerPortEntity port) || port.isRemoved() || port.amount()!=0) return false;
            for(Direction side:Direction.values())
                if(AtmosphericDistillerBlock.isFluidPort(state,side)&&!DistillerTankAccess.empty(level,pos,state,port,side)) return false;
        }
        return true;
    }

    private static boolean volumeUnoccupied(ServerLevel level,Selection target) {
        BlockPos o=target.origin(); MachineLayout kind=target.layout();
        AABB volume=new AABB(o.getX(),o.getY(),o.getZ(),o.getX()+kind.worldWidth(target.facing()),
                o.getY()+kind.height,o.getZ()+kind.worldDepth(target.facing()));
        return level.getEntitiesOfClass(LivingEntity.class,volume,e->e.isAlive()&&!e.isSpectator()).isEmpty();
    }

    /** Non-wrench interaction opens the intact formed machine's own menu. */
    public static InteractionResult use(Level level, Player player, BlockPos clicked, InteractionHand hand, Direction clickedFace) {
        if(player==null||player.isSpectator()||FORMING.get()||!ready(level,clicked)) return InteractionResult.PASS;
        ItemStack stack=player.getItemInHand(hand); BlockState clickedState=level.getBlockState(clicked);
        MachineLayout hitKind=MachineLayout.of(clickedState);
        if(!DistillerWrench.matches(stack)) {
            if(hitKind==null||player.isShiftKeyDown()) return InteractionResult.PASS;
            Selection target=formedTarget(clicked,clickedState);
            if(target==null) return InteractionResult.FAIL;
            if(level instanceof ServerLevel && player instanceof ServerPlayer sp) {
                if(!machinePattern(level,target)||!level.mayInteract(player,clicked)) return InteractionResult.FAIL;
                DistillerMenuOpening.open(sp,target.origin(),target.facing(),clicked);
            }
            return level.isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
        }
        Selection target;
        if(hitKind!=null) {
            if(!player.isShiftKeyDown()) return level.isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
            target=formedTarget(clicked,clickedState);
            if(target==null||!machinePattern(level,target)) return InteractionResult.FAIL;
            if(level instanceof ServerLevel server&&!emptyTanks(server,target)) {
                if(player instanceof ServerPlayer sp&&sp.connection!=null)
                    sp.sendSystemMessage(Component.translatable(target.layout()==MachineLayout.CRACKER?"message.buildcraftpetroleum.cracking_unit.tanks_not_empty":"message.buildcraftpetroleum.distiller.tanks_not_empty"),true);
                return InteractionResult.FAIL;
            }
        } else {
            if(!clickedState.is(Blocks.IRON_BLOCK)) return InteractionResult.PASS;
            target=findIronTarget(level,clicked,player.getDirection().getOpposite());
            if(target==null) return InteractionResult.PASS;
        }
        if(!level.isClientSide()) {
            for(int part=0;part<target.layout().count;part++) {
                BlockPos pos=target.origin().offset(target.layout().offset(part,target.facing()));
                if(!permitted(level,player,pos,clickedFace,stack)) return InteractionResult.FAIL;
            }
        }
        return level.isClientSide()?InteractionResult.SUCCESS:InteractionResult.CONSUME;
    }

    // Compatibility entry points for the atmospheric distiller's existing callers.
    static boolean finishHeldDismantle(ServerLevel level,Player player,BlockPos clicked,InteractionHand hand,
            Direction clickedFace,BlockPos origin,Direction facing) {
        return finishHeldDismantle(level,player,clicked,hand,clickedFace,new Selection(MachineLayout.DISTILLER,origin,facing));
    }
    static boolean finishHeldFormation(ServerLevel level,Player player,BlockPos clicked,InteractionHand hand,
            Direction clickedFace,BlockPos origin,Direction facing) {
        return finishHeldFormation(level,player,clicked,hand,clickedFace,new Selection(MachineLayout.DISTILLER,origin,facing));
    }

    static boolean finishHeldDismantle(ServerLevel level,Player player,BlockPos clicked,InteractionHand hand,
            Direction clickedFace,Selection target) {
        if(player==null||player.isSpectator()||!player.isAlive()||FORMING.get()||!player.isShiftKeyDown()||!ready(level,clicked)) return false;
        ItemStack stack=player.getItemInHand(hand);
        if(!DistillerWrench.matches(stack)||!target.equals(formedTarget(clicked,level.getBlockState(clicked)))||!machinePattern(level,target)) return false;
        List<Change> changes=new ArrayList<>(target.layout().count);
        for(int part=0;part<target.layout().count;part++) {
            BlockPos pos=target.origin().offset(target.layout().offset(part,target.facing()));
            if(!permitted(level,player,pos,clickedFace,stack)) return false;
            changes.add(new Change(pos,level.getBlockState(pos),Blocks.IRON_BLOCK.defaultBlockState()));
        }
        if(!machinePattern(level,target)||!emptyTanks(level,target)||!volumeUnoccupied(level,target)) return false;
        return apply(level,changes);
    }

    static boolean finishHeldFormation(ServerLevel level,Player player,BlockPos clicked,InteractionHand hand,
            Direction clickedFace,Selection target) {
        if(player==null||player.isSpectator()||!player.isAlive()||FORMING.get()) return false;
        ItemStack stack=player.getItemInHand(hand);
        if(!DistillerWrench.matches(stack)||player.getDirection().getOpposite()!=target.facing()
                ||!target.equals(findIronTarget(level,clicked,target.facing()))) return false;
        List<Change> changes=new ArrayList<>(target.layout().count);
        for(int part=0;part<target.layout().count;part++) {
            BlockPos pos=target.origin().offset(target.layout().offset(part,target.facing()));
            BlockState before=Blocks.IRON_BLOCK.defaultBlockState();
            if(!ready(level,pos)||!level.getBlockState(pos).equals(before)||!permitted(level,player,pos,clickedFace,stack)) return false;
            changes.add(new Change(pos,before,partState(target.layout(),part,target.facing())));
        }
        return apply(level,changes);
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
            LOG.warning("Multiblock assembly interrupted: " + ex);
            return false;
        } finally {
            if (!complete) {
                for (int i = applied.size() - 1; i >= 0; i--) {
                    Change c = applied.get(i);
                    try {
                        if (level.getBlockState(c.pos()).equals(c.after())) MultiblockIntegrity.replace(level, c.pos(), c.after(), c.before(), QUIET_FLAGS);
                    } catch (RuntimeException ex) {
                        LOG.severe("Multiblock rollback failed at " + c.pos() + ": " + ex);
                    }
                }
            }
            for (Change c : applied) {
                try { DistillerNeighborUpdates.notify(level, c.pos()); }
                catch (RuntimeException ex) { LOG.warning("Multiblock neighbor update at " + c.pos() + ": " + ex); }
            }
            FORMING.remove();
        }
    }
}
