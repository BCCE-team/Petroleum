package net.minecraft.world.level;
import java.util.*;import net.minecraft.core.BlockPos;import net.minecraft.world.level.block.state.BlockState;import net.minecraft.world.level.block.Block;
public class Level {
 public final Map<BlockPos,BlockState> states=new HashMap<>();
 public final Map<BlockPos,Object> entities=new HashMap<>();
 public final Set<BlockPos> unloaded=new HashSet<>();
 public boolean broken,client;public boolean isClientSide(){return client;}
 public boolean hasChunkAt(BlockPos p){return !unloaded.contains(p);}
 public BlockState getBlockState(BlockPos p){return states.getOrDefault(p,new BlockState(new Block()));}
 public Object getBlockEntity(BlockPos p){return entities.get(p);}
 public int syncs;public void sendBlockUpdated(BlockPos p,BlockState old,BlockState now,int flags){syncs++;}
 public void setBlock(BlockPos p,BlockState s,int flags){states.put(p,s);}
}
