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
    private static AtmosphericDistillerBlock distiller, cracker, polymerizer, press, purifier, vacuum;

    record Selection(MachineLayout layout, BlockPos origin, Direction facing) {}

    private DistillerConstruction() {}

    static void bind(AtmosphericDistillerBlock block) {
        switch(block.layout()) { case CRACKER -> cracker=block; case DISTILLER -> distiller=block; case POLYMERIZER -> polymerizer=block; case PRESS -> press=block; case PURIFIER -> purifier=block; case VACUUM -> vacuum=block; }
    }

    private static AtmosphericDistillerBlock block(MachineLayout layout) { return switch(layout) { case CRACKER -> cracker; case DISTILLER -> distiller; case POLYMERIZER -> polymerizer; case PRESS -> press; case PURIFIER -> purifier; case VACUUM -> vacuum; }; }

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

    /** Exact unoxidized copper for the press; earlier machines still use iron. */
    static Block constructionBlock(MachineLayout layout) {
        return layout==MachineLayout.PRESS?DistillerCopperBlock.value():Blocks.IRON_BLOCK;
    }

    private static boolean material(Level level, BlockPos pos, MachineLayout layout) {
        return ready(level, pos) && level.getBlockState(pos).is(constructionBlock(layout));
    }

    static boolean ironPattern(Level level, BlockPos origin) {
        return ironPattern(level,new Selection(MachineLayout.DISTILLER,origin,Direction.NORTH));
    }

    static boolean ironPattern(Level level, Selection target) {
        MachineLayout kind=target.layout(); BlockPos origin=target.origin();
        int width=kind.worldWidth(target.facing()), depth=kind.worldDepth(target.facing()), height=kind.height;
        for (int x : new int[]{0,width-1}) for (int y : new int[]{0,height-1}) for (int z : new int[]{0,depth-1})
            if (!material(level,origin.offset(x,y,z),kind)) return false;
        for (int y=0;y<height;y++) for (int z=0;z<depth;z++) for (int x=0;x<width;x++)
            if (!material(level,origin.offset(x,y,z),kind)) return false;
        return true;
    }

    private record Search(BlockPos origin,boolean ambiguous) {}

    private static Search search(Level level,BlockPos clicked,MachineLayout layout,Direction facing) {
        if (!material(level,clicked,layout) || block(layout)==null) return new Search(null,false);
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
        if (material(level,clicked,MachineLayout.PRESS)) {
            Search plastic=search(level,clicked,MachineLayout.PRESS,facing);
            return plastic.ambiguous()||plastic.origin()==null?null:new Selection(MachineLayout.PRESS,plastic.origin(),facing);
        }
        Search vacuum=search(level,clicked,MachineLayout.VACUUM,facing);
        if(vacuum.ambiguous()) return null;
        if(vacuum.origin()!=null) return new Selection(MachineLayout.VACUUM,vacuum.origin(),facing);
        Search large=search(level,clicked,MachineLayout.CRACKER,facing);
        if(large.ambiguous()) return null;
        if(large.origin()!=null) return new Selection(MachineLayout.CRACKER,large.origin(),facing);
        Search small=search(level,clicked,MachineLayout.DISTILLER,facing);
        if(small.ambiguous()) return null;
        if(small.origin()!=null) return new Selection(MachineLayout.DISTILLER,small.origin(),facing);
        Search polymer=search(level,clicked,MachineLayout.POLYMERIZER,facing);
        if(polymer.ambiguous()) return null;
        if(polymer.origin()!=null) return new Selection(MachineLayout.POLYMERIZER,polymer.origin(),facing);
        Search clean=search(level,clicked,MachineLayout.PURIFIER,facing);
        return clean.ambiguous()||clean.origin()==null?null:new Selection(MachineLayout.PURIFIER,clean.origin(),facing);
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
        if (!(level instanceof ServerLevel server) || FORMING.get() || !ready(level, anyMachinePart)) return false;
        Selection target=formedTarget(anyMachinePart,level.getBlockState(anyMachinePart));
        if(target==null||!machinePattern(level,target))return false;
        return DistillerProcessing.terminal(server,target.origin(),target.facing(),target.layout(),lit);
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
            if(kind.isTerminalPart(part)) expected=expected.setValue(AtmosphericDistillerBlock.LIT,actual.getValue(AtmosphericDistillerBlock.LIT));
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
            if(!(level.getBlockEntity(pos) instanceof AtmosphericDistillerPortEntity port) || port.isRemoved() || port.amount()!=0 || !port.productStack().isEmpty()) return false;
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
                    sp.sendSystemMessage(Component.translatable(switch(target.layout()) { case CRACKER -> "message.buildcraftpetroleum.cracking_unit.tanks_not_empty"; case POLYMERIZER -> "message.buildcraftpetroleum.polymerization_unit.not_empty"; case PRESS -> "message.buildcraftpetroleum.plastic_press.not_empty"; case PURIFIER -> "message.buildcraftpetroleum.fuel_purifier.not_empty"; case VACUUM -> "message.buildcraftpetroleum.vacuum_distiller.not_empty"; case DISTILLER -> "message.buildcraftpetroleum.distiller.tanks_not_empty"; }),true);
                return InteractionResult.FAIL;
            }
        } else {
            if(!clickedState.is(Blocks.IRON_BLOCK)&&!clickedState.is(constructionBlock(MachineLayout.PRESS))) return InteractionResult.PASS;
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
        // Old presses assembled before the copper recipe retain their original iron investment.
        boolean copper=target.layout()==MachineLayout.PRESS && pressCopper(level,target);
        BlockState refund=(copper?constructionBlock(MachineLayout.PRESS):Blocks.IRON_BLOCK).defaultBlockState();
        List<Change> changes=new ArrayList<>(target.layout().count);
        for(int part=0;part<target.layout().count;part++) {
            BlockPos pos=target.origin().offset(target.layout().offset(part,target.facing()));
            if(!permitted(level,player,pos,clickedFace,stack)) return false;
            changes.add(new Change(pos,level.getBlockState(pos),refund));
        }
        if(!machinePattern(level,target)||!emptyTanks(level,target)||!volumeUnoccupied(level,target)) return false;
        return apply(level,changes,target,false,copper);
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
            BlockState before=constructionBlock(target.layout()).defaultBlockState();
            if(!ready(level,pos)||!level.getBlockState(pos).equals(before)||!permitted(level,player,pos,clickedFace,stack)) return false;
            changes.add(new Change(pos,before,partState(target.layout(),part,target.facing())));
        }
        return apply(level,changes,target,true,target.layout()==MachineLayout.PRESS);
    }

    private static AtmosphericDistillerPortEntity pressController(Level level,Selection target) {
        return DistillerProcessing.port(level,target.origin(),target.facing(),target.layout(),target.layout().energyPart);
    }

    private static boolean pressCopper(Level level,Selection target) {
        var controller=pressController(level,target);
        return controller!=null&&controller.pressCopperAssembly();
    }

    private static void markCopper(Level level,Selection target) {
        var controller=pressController(level,target);
        if(controller==null)throw new IllegalStateException("Missing formed press controller");
        controller.markPressCopperAssembly();
    }

    private static boolean apply(Level level,List<Change> changes,Selection target,boolean formation,boolean copper) {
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
            if(formation&&copper)markCopper(level,target);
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
            // If rollback recreated the controller, retain the original copper material marker.
            if(!complete&&!formation&&copper) {
                try { markCopper(level,target); }
                catch(RuntimeException ex) { LOG.severe("Press material rollback failed: "+ex); }
            }
            for (Change c : applied) {
                try { DistillerNeighborUpdates.notify(level, c.pos()); }
                catch (RuntimeException ex) { LOG.warning("Multiblock neighbor update at " + c.pos() + ": " + ex); }
            }
            FORMING.remove();
        }
    }
}
