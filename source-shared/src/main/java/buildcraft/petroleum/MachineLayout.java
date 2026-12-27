package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Canonical model grid and connection layout shared by all loaders and the preview. */
enum MachineLayout {
    DISTILLER(4,4,8,1,8,17),
    CRACKER(6,3,8,6,3,-1);

    final int width, depth, height, count, energyPart, inputPart, terminalPart;
    MachineLayout(int width,int depth,int height,int energyPart,int inputPart,int terminalPart) {
        this.width=width; this.depth=depth; this.height=height; this.count=width*depth*height;
        this.energyPart=energyPart; this.inputPart=inputPart; this.terminalPart=terminalPart;
    }
    static MachineLayout of(BlockState state) {
        return state.getBlock() instanceof AtmosphericDistillerBlock block ? block.layout() : null;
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
    Direction energySide() { return this==CRACKER ? Direction.WEST : Direction.NORTH; }
    Direction fluidSide(int part) {
        if (this==CRACKER) {
            // Generated from the physical flange centers: x + 6*z + 18*y.
            return switch(part) {case 3 -> Direction.NORTH; case 11 -> Direction.EAST; case 15 -> Direction.SOUTH; default -> null;};
        }
        return switch(part) {case 8,56,88 -> Direction.WEST; case 43,75,107 -> Direction.EAST; default -> null;};
    }
}
