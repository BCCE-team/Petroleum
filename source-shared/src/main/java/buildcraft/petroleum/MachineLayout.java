package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Canonical model grid and connection layout shared by all loaders and the preview. */
enum MachineLayout {
    DISTILLER(4,4,8,1,8,17),
    CRACKER(6,4,6,6,3,25),
    POLYMERIZER(5,3,4,12,5,18,19),
    PRESS(5,4,3,17,5,33,34),
    PURIFIER(5,3,3,12,5,17),
    VACUUM(6,4,7,21,6,27,28);

    final int width, depth, height, count, energyPart, inputPart;
    final int[] terminalParts;
    MachineLayout(int width,int depth,int height,int energyPart,int inputPart,int... terminalParts) {
        this.width=width; this.depth=depth; this.height=height; this.count=width*depth*height;
        this.energyPart=energyPart; this.inputPart=inputPart; this.terminalParts=terminalParts;
    }
    static MachineLayout of(BlockState state) {
        return state.getBlock() instanceof AtmosphericDistillerBlock block ? block.layout() : null;
    }
    boolean isTerminalPart(int part) {
        for(int terminal:terminalParts)if(part==terminal)return true;
        return false;
    }
    boolean validPart(int part) { return part>=0 && part<count; }
    int worldWidth(Direction facing) { return (DistillerConstruction.turns(facing)&1)==0?width:depth; }
    int worldDepth(Direction facing) { return (DistillerConstruction.turns(facing)&1)==0?depth:width; }
    BlockPos offset(int part, Direction facing) {
        if (!validPart(part)) throw new IllegalArgumentException("Invalid "+this+" part: "+part);
        int x=part%width,y=part/(width*depth),z=(part/width)%depth;
        // Cell rotation differs from vertex rotation by one block at the mirrored boundary.
        return switch (facing) {
            case NORTH -> new BlockPos(x,y,z);
            case EAST -> new BlockPos(depth-1-z,y,x);
            case SOUTH -> new BlockPos(width-1-x,y,depth-1-z);
            case WEST -> new BlockPos(z,y,width-1-x);
            default -> throw new IllegalArgumentException("Horizontal facing required");
        };
    }
    BlockPos originOf(BlockPos pos,int part,Direction facing) {
        BlockPos o=offset(part,facing);
        return pos.offset(-o.getX(),-o.getY(),-o.getZ());
    }
    boolean contains(BlockPos origin,BlockPos pos,Direction facing) {
        int x=pos.getX()-origin.getX(), y=pos.getY()-origin.getY(), z=pos.getZ()-origin.getZ();
        return x>=0&&x<worldWidth(facing)&&y>=0&&y<height&&z>=0&&z<worldDepth(facing);
    }
    float rotateX(float x,float z,Direction facing) {
        return switch(facing) { case EAST -> depth-z; case SOUTH -> width-x; case WEST -> z; default -> x; };
    }
    float rotateZ(float x,float z,Direction facing) {
        return switch(facing) { case EAST -> x; case SOUTH -> depth-z; case WEST -> width-x; default -> z; };
    }
    Direction energySide() { return this==VACUUM ? Direction.SOUTH : this==POLYMERIZER || this==PURIFIER ? Direction.SOUTH : this==PRESS ? Direction.SOUTH : this==CRACKER ? Direction.WEST : Direction.NORTH; }
    Direction itemSide(int part) { return this==PRESS && part==9 ? Direction.EAST : this==POLYMERIZER && part==9 ? Direction.EAST : null; }
    Direction itemInputSide(int part) { return this==PRESS && (part==1 || part==3) ? Direction.NORTH : null; }
    Direction fluidSide(int part) {
        if (this==VACUUM) return part==inputPart ? Direction.WEST : (part==11 || part==23) ? Direction.EAST : null;
        if (this==PRESS) return part==inputPart ? Direction.WEST : null;
        if (this==POLYMERIZER || this==PURIFIER) return part==inputPart ? Direction.WEST : part==9 ? Direction.EAST : null;
        if (this==CRACKER) {
            // Generated from the physical flange centers: x + 6*z + 24*y.
            return switch(part) {case 3 -> Direction.NORTH; case 11 -> Direction.EAST; case 21 -> Direction.SOUTH; default -> null;};
        }
        return switch(part) {case 8,56,88 -> Direction.WEST; case 43,75,107 -> Direction.EAST; default -> null;};
    }
}
