package net.minecraft.world.level.block.state;
import net.minecraft.world.level.block.Block;
import java.util.*;
public class BlockState {
 public record Property<T>() {}
 private final Block block;private final Map<Property<?>,Object> values=new IdentityHashMap<>();
 public BlockState(Block b){block=b;} public Block getBlock(){return block;}
 @SuppressWarnings("unchecked") public <T>T getValue(Property<T> p){return (T) values.get(p);}
 public <T>BlockState setValue(Property<T> p,T value){values.put(p,value);return this;}
}
