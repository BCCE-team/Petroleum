package buildcraft.petroleum;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
final class PolymerizationProcessingTest {
 static final int B=1000*DistillerStorage.UNIT,O=2*B,C=DistillerStorage.CAPACITY;
 static final long MJ=PolymerizationProcessing.COST;
 static final Fluid RAW=DistillerRegistry.fluid(Petroleum.ID+":polymer_feedstock"),
                    PLASTIC=DistillerRegistry.fluid(Petroleum.ID+":liquid_plastic"),
                    OTHER=DistillerRegistry.fluid(Petroleum.ID+":naphtha");
 static int checks=0;
 static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static final class Rig {
  final ServerLevel level=new ServerLevel();
  final Direction dir;final BlockPos origin=new BlockPos(-29,72,17);
  final MachineLayout layout=MachineLayout.POLYMERIZER;
  final AtmosphericDistillerBlock block=new AtmosphericDistillerBlock(layout);
  final AtmosphericDistillerPortEntity motor,input,output;
  Rig(Direction d){dir=d;motor=make(layout.energyPart);input=make(layout.inputPart);output=make(9);
   for(int part:layout.terminalParts)level.states.put(pos(part),new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,dir).setValue(AtmosphericDistillerBlock.LIT,false));
  }
  void lit(boolean expected){for(int part:layout.terminalParts)ok(level.getBlockState(pos(part)).getValue(AtmosphericDistillerBlock.LIT)==expected,"screen state "+part);}

  BlockPos pos(int part){return origin.offset(layout.offset(part,dir));}
  AtmosphericDistillerPortEntity make(int part){
   var s=new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,dir);
   var p=new AtmosphericDistillerPortEntity(pos(part),s);p.level=level;level.states.put(pos(part),s);level.entities.put(pos(part),p);return p;
  }
  void tick(){PolymerizationProcessing.tick(level,pos(layout.energyPart),motor.getBlockState(),motor);}
  void ticks(int n){for(int i=0;i<n;i++)tick();}
  void initial(int in,int out,long energy){input.replaceContents(RAW,in,true);output.replaceContents(PLASTIC,out,true);motor.receive(energy,true);}
 }
 public static void main(String[] args){
  ok(RAW!=Fluids.EMPTY&&PLASTIC!=Fluids.EMPTY&&RAW!=PLASTIC,"registered distinct fluids");
  ok(!PetroleumFraction.LIQUID_PLASTIC.isGas(),"plastic liquid");
  ok(!CrackingUnitProcessing.acceptsFeed(PLASTIC),"cracker rejects final product");
  for(Direction d:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
   Rig a=new Rig(d);
   ok(a.input.insert(PLASTIC,B,false)==0&&a.input.insert(OTHER,B,true)==0,"wrong feed blocked");
   ok(a.output.insert(RAW,B,true)==0&&a.output.insert(PLASTIC,B,true)==0,"output cannot insert");
   ok(a.input.insert(RAW,C+1,false)==C&&a.input.amount()==0,"simulate capacity");
   a.lit(false);a.initial(B+1,0,MJ);a.ticks(199);a.lit(true);
   ok(a.motor.progress()==199&&a.motor.energy()==MJ&&a.input.amount()==B+1&&a.output.amount()==0,"no early debit");
   a.tick();a.lit(true);
   ok(a.motor.progress()==0&&a.motor.energy()==0&&a.input.amount()==1&&a.output.amount()==O&&a.output.fluid()==PLASTIC,"exact one-to-two batch");
   a.ticks(220);a.lit(false);ok(a.output.amount()==O&&a.input.amount()==1,"no free repeats");
   ok(a.output.extract(PLASTIC,O,false)==O&&a.output.amount()==O,"simulation extract");
   ok(a.output.extract(PLASTIC,O,true)==O&&a.output.fluid()==Fluids.EMPTY,"output extract");
   Rig b=new Rig(d);b.initial(B,C-O+1,MJ);b.ticks(220);b.lit(false);
   ok(b.motor.progress()==0&&b.input.amount()==B&&b.motor.energy()==MJ,"one droplet too full blocks batch");
   b.output.extract(PLASTIC,1,true);b.ticks(200);
   ok(b.output.amount()==C&&b.motor.energy()==0&&b.input.fluid()==Fluids.EMPTY,"exact capacity");
   Rig c=new Rig(d);c.initial(B,0,MJ-1);c.ticks(220);
   ok(c.motor.progress()==0&&c.input.amount()==B,"insufficient MJ");
   c.motor.receive(1,true);c.ticks(90);c.lit(true);ok(c.motor.progress()==90,"first partial phase");
   c.level.unloaded.add(c.pos(9));c.ticks(200);c.lit(false);ok(c.motor.progress()==90&&c.motor.energy()==MJ,"unloaded outlet pauses");
   c.level.unloaded.clear();c.output.replaceContents(OTHER,1,true);c.ticks(200);
   ok(c.motor.progress()==90&&c.input.amount()==B&&c.output.fluid()==OTHER,"mixed output blocked");
   c.output.replaceContents(Fluids.EMPTY,0,true);c.level.broken=true;c.ticks(200);
   ok(c.motor.progress()==90&&c.motor.energy()==MJ,"broken structure blocks");
   c.level.broken=false;
   // A screen fragment in an unloaded chunk must not be force-loaded.
   c.tick();c.lit(true);c.level.unloaded.add(c.pos(19));c.level.broken=true;c.tick();
   ok(!c.level.getBlockState(c.pos(18)).getValue(AtmosphericDistillerBlock.LIT),"loaded fragment cleared");
   c.level.unloaded.clear();c.tick();c.lit(false);c.level.broken=false;
   c.motor.restoreProgress(90);
   // Same persistence methods invoked by the NBT implementations on reload.
   Rig saved=new Rig(d);
   saved.input.restore(c.input.savedFluid(),c.input.savedAmount(),c.input.savedEnergy());
   saved.output.restore(c.output.savedFluid(),c.output.savedAmount(),c.output.savedEnergy());
   saved.motor.restore(c.motor.savedFluid(),c.motor.savedAmount(),c.motor.savedEnergy());
   saved.motor.restoreProgress(c.motor.savedProgress());
   saved.motor.restoreCrackingBatch("");
   saved.ticks(109);ok(saved.motor.progress()==199&&saved.output.amount()==0,"persisted progress resumes exactly");
   saved.tick();ok(saved.output.amount()==O&&saved.input.amount()==0&&saved.motor.energy()==0,"reload batch finishes");
   Rig e=new Rig(d);e.initial(B-1,0,MJ);e.ticks(300);ok(e.motor.progress()==0&&e.input.amount()==B-1,"sub-bucket cannot craft");
   e.input.insert(RAW,1,true);e.ticks(50);e.input.extract(RAW,B,true);e.tick();ok(e.motor.progress()==0,"empty input resets");
   e.input.insert(RAW,B,true);e.ticks(200);ok(e.output.amount()==O,"refill works");
   Rig f=new Rig(d);f.initial(C,0,MJ);
   for(int i=0;i<8;i++){
    if(i>0)f.motor.receive(MJ,true);
    f.ticks(200);ok(f.input.amount()==C-(i+1)*B&&f.output.amount()==(i+1)*O&&f.motor.energy()==0,"8 batches doubled");
   }
   ok(f.output.amount()==C&&f.input.amount()==C/2,"full output reached");
   f.motor.receive(MJ,true);f.ticks(300);
   ok(f.output.amount()==C&&f.input.amount()==C/2&&f.motor.energy()==MJ,"full tank stops next batch");
   f.output.extract(PLASTIC,O,true);f.ticks(200);
   ok(f.output.amount()==C&&f.input.amount()==C/2-B&&f.motor.energy()==0,"drain and resume");
  }
  System.out.println("POLYMERIZATION PASS "+checks+" JVM checks");
 }
}
