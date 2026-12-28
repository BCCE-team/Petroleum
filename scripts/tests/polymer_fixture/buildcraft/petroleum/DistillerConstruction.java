package buildcraft.petroleum;
import net.minecraft.core.*;import net.minecraft.world.level.Level;
final class DistillerConstruction {
 record Selection(MachineLayout layout,BlockPos origin,Direction facing){}
 static int turns(Direction f){return f.ordinal();}
 static BlockPos originOf(BlockPos p,int part,Direction f){return MachineLayout.DISTILLER.originOf(p,part,f);}
 static BlockPos rotatedOffset(int part,Direction f){return MachineLayout.DISTILLER.offset(part,f);}
 static boolean machinePattern(Level l,Selection s){return !l.broken;}
 static boolean machinePattern(Level l,BlockPos p,Direction f){return !l.broken;}
}
