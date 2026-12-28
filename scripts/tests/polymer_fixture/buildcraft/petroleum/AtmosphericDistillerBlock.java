package buildcraft.petroleum;
import net.minecraft.core.Direction;import net.minecraft.world.level.block.Block;import net.minecraft.world.level.block.state.BlockState.Property;
final class AtmosphericDistillerBlock extends Block {
 static final Property<Integer> PART=new Property<>();
 static final Property<Direction> FACING=new Property<>();
 static final Property<Boolean> LIT=new Property<>();
 static final int ENERGY_PORT_PART=1,TERMINAL_PART=17;
 private final MachineLayout layout;
 AtmosphericDistillerBlock(MachineLayout l){layout=l;}
 MachineLayout layout(){return layout;}
}
