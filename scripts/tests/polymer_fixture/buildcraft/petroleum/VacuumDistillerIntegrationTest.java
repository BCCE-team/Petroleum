package buildcraft.petroleum;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;

final class VacuumDistillerIntegrationTest {
 static int checks;
 static void ok(boolean s,String m){checks++;if(!s)throw new AssertionError(m);}
 static Fluid fluid(String id){return DistillerRegistry.fluid(Petroleum.ID+":"+id);}
 static final MachineLayout L=MachineLayout.VACUUM;
 static AtmosphericDistillerPortEntity port(ServerLevel level, Direction facing,int n){
  BlockPos p=L.offset(n,facing);
  BlockState s=new BlockState(new AtmosphericDistillerBlock(L)).setValue(AtmosphericDistillerBlock.PART,n).setValue(AtmosphericDistillerBlock.FACING,facing);
  AtmosphericDistillerPortEntity result=new AtmosphericDistillerPortEntity(p,s);result.level=level;level.states.put(p,s);level.entities.put(p,result);return result;
 }
 public static void main(String[] args){
  ok(L.width==6&&L.depth==4&&L.height==7&&L.count==168,"dimensions");
  ok(L.energyPart==21&&L.inputPart==6&&L.energySide()==Direction.SOUTH,"energy and feed");
  for(Direction d:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
   Set<BlockPos> coords=new HashSet<>();
   for(int i=0;i<168;i++){
    BlockPos p=L.offset(i,d);
    ok(coords.add(p),"unique cell");
    ok(L.originOf(p,i,d).equals(new BlockPos(0,0,0)),"inverse");
    ok(L.contains(new BlockPos(0,0,0),p,d),"in bounds");
    ok(L.isTerminalPart(i)==(i==27||i==28)&&L.itemSide(i)==null&&L.itemInputSide(i)==null,"no item port; terminal only at display");
    Direction expected=i==6?Direction.WEST:i==11||i==23?Direction.EAST:null;
    ok(L.fluidSide(i)==expected,"only 3 fluid ports");
   }
   ServerLevel world=new ServerLevel();
   var in=port(world,d,6);var out=port(world,d,11);var out2=port(world,d,23);var energy=port(world,d,21);
   for(var f:PetroleumFraction.values())ok(in.accepts(fluid(f.id))==(f==PetroleumFraction.MAZUT),"exact input filter");
   ok(in.insert(fluid("mazut"),81000,true)==81000,"store feed");
   ok(in.amount()==81000&&in.canExtractExternally(),"recover feed");
   ok(in.extract(fluid("mazut"),81000,true)==81000&&in.amount()==0,"extract feed");
   ok(out.insert(fluid("mazut"),1000,true)==0&&out2.insert(fluid("mazut"),1000,true)==0,"no output insertion");
   ok(energy.receive(25000,true)==25000&&energy.energy()==25000,"energy storage");
   ok(out.energyCapacity()==0&&in.energyCapacity()==0&&out2.energyCapacity()==0,"single MJ port");
   for(int part:L.terminalParts){var p=L.offset(part,d);world.states.put(p,new BlockState(new AtmosphericDistillerBlock(L)).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,d).setValue(AtmosphericDistillerBlock.LIT,false));}
   Fluid mazut=fluid("mazut"),vgo=fluid("vacuum_gas_oil"),residue=DistillerRegistry.fluid("buildcraftenergy:oil_residue_heat_1");
   int B=81000,H=B/2,C=DistillerStorage.CAPACITY,T=VacuumDistillerProcessing.TICKS;
   long cost=VacuumDistillerProcessing.COST;
   Runnable tick=()->VacuumDistillerProcessing.tick(world,L.offset(21,d),energy.getBlockState(),energy);
   in.insert(mazut,B-1,true);energy.receive(cost-25000,true);
   for(int t=0;t<T;t++)tick.run();
   ok(energy.progress()==0&&in.amount()==B-1&&energy.energy()==cost,"insufficient feed stalls");
   in.insert(mazut,1,true);out.replaceContents(vgo,C-H+1,true);
   for(int t=0;t<T;t++)tick.run();
   ok(energy.progress()==0&&out.amount()==C-H+1&&out2.amount()==0&&in.amount()==B,"full VGO stalls atomically");
   out.replaceContents(vgo,0,true);out2.replaceContents(residue,C-H+1,true);
   for(int t=0;t<T;t++)tick.run();
   ok(energy.progress()==0&&out.amount()==0&&out2.amount()==C-H+1&&energy.energy()==cost,"full residue stalls atomically");
   out2.replaceContents(residue,0,true);world.broken=true;tick.run();ok(energy.progress()==0,"broken structure stalls");
   world.broken=false;
   for(int t=0;t<T-1;t++)tick.run();
   ok(energy.progress()==T-1&&energy.energy()==cost&&in.amount()==B&&out.amount()==0&&out2.amount()==0,"no early debit");
   for(int part:L.terminalParts)ok(world.getBlockState(L.offset(part,d)).getValue(AtmosphericDistillerBlock.LIT),"working display");
   tick.run();
   ok(energy.progress()==0&&energy.energy()==0&&in.amount()==0,"exact debit");
   ok(out.fluid()==vgo&&out.amount()==H&&out2.fluid()==residue&&out2.amount()==H,"both exact outputs");
   tick.run();
   for(int part:L.terminalParts)ok(!world.getBlockState(L.offset(part,d)).getValue(AtmosphericDistillerBlock.LIT),"idle display");
   ok(out.extract(vgo,H,true)==H&&out2.extract(residue,H,true)==H,"both extractable");
   var recipe=CrackingUnitProcessing.recipe(CrackingMode.FUEL,vgo);
   ok(recipe!=null&&recipe.primary()==PetroleumFraction.NAPHTHA&&recipe.primaryMb()==600&&recipe.secondary()==PetroleumFraction.GAS_OIL&&recipe.secondaryMb()==400,"existing VGO chain");
   // Unknown/missing external fluid must never silently convert into anything else.
   DistillerRegistry.FLUIDS.remove("buildcraftenergy:oil_residue_heat_1");
   in.insert(mazut,B,true);energy.receive(cost,true);tick.run();
   ok(energy.progress()==0&&energy.energy()==cost&&in.amount()==B,"missing BCCE fluid stalls safely");
   DistillerRegistry.FLUIDS.put("buildcraftenergy:oil_residue_heat_1",residue);
  }
  System.out.println("VACUUM_NATIVE_CHECKS "+checks);
 }
}
