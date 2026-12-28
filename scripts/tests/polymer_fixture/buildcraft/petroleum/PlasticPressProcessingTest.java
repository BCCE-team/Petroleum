package buildcraft.petroleum;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.item.*;
import java.util.*;

final class PlasticPressProcessingTest {
 static final int B=1000*DistillerStorage.UNIT,T=PlasticPressProcessing.TICKS;
 static final long MJ=PlasticPressProcessing.COST;
 static final Fluid PLASTIC=DistillerRegistry.fluid(Petroleum.ID+":liquid_plastic"),RAW=DistillerRegistry.fluid(Petroleum.ID+":polymer_feedstock");
 static final DyeItem RED=new DyeItem(DyeColor.RED),BLUE=new DyeItem(DyeColor.BLUE);
 static int checks=0;
 static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static final class Rig {
  final ServerLevel level=new ServerLevel();
  final Direction facing; final BlockPos origin=new BlockPos(-91,20,7);
  final MachineLayout layout=MachineLayout.PRESS;final AtmosphericDistillerBlock block=new AtmosphericDistillerBlock(layout);
  final AtmosphericDistillerPortEntity motor,input,dye,additive,output;
  Rig(Direction d){facing=d;motor=make(layout.energyPart);input=make(layout.inputPart);dye=make(1);additive=make(3);output=make(9);
    for(int part:layout.terminalParts)level.states.put(pos(part),new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,d).setValue(AtmosphericDistillerBlock.LIT,false));}
  BlockPos pos(int part){return origin.offset(layout.offset(part,facing));}
  AtmosphericDistillerPortEntity make(int part){var s=new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,facing);
    var p=new AtmosphericDistillerPortEntity(pos(part),s);p.level=level;level.states.put(pos(part),s);level.entities.put(pos(part),p);return p;}
  void tick(){PlasticPressProcessing.tick(level,pos(layout.energyPart),motor.getBlockState(),motor);}
  void ticks(int n){while(n-->0)tick();}
  void initial(int amount){input.insert(PLASTIC,amount,true);motor.receive(MJ,true);}
  void assertIdle(){ok(motor.progress()==0&&motor.pressRenderStack().isEmpty(),"idle display");for(int i:layout.terminalParts)ok(!level.getBlockState(pos(i)).getValue(AtmosphericDistillerBlock.LIT),"idle terminal");}
 }
 public static void main(String[] args){
  ok(PlasticPressRecipes.count()==22,"recipe catalogue");
  int obsidian=-1,bag=-1,obsidianBag=-1;
  int[] yields={8,16,12,20,8,16,12,20,8,16,12,6,12,9,4,8,6,1,1,1,1,1};
  int[] costs={1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,1000,350,1000,1500,1800,2000};
  Set<Item> plain=new HashSet<>(),colored=new HashSet<>();
  for(int i=0;i<PlasticPressRecipes.count();i++){
    ItemStack p=PlasticPressRecipes.stack(i,ItemStack.EMPTY),c=PlasticPressRecipes.stack(i,new ItemStack(RED));
    ok(!p.isEmpty()&&!c.isEmpty()&&p.getCount()==yields[i]&&c.getCount()==yields[i],"recipe "+i);
    ok(plain.add(p.getItem())&&colored.add(c.getItem()),"unique recipe "+i);
    ok((p.getItem()!=c.getItem())==PlasticPressRecipes.acceptsDye(i),"dye distinction");
    ok(PlasticPressRecipes.obsidianCost(i)==(i>=14&&i<=16||i==21?2:0),"additive cost "+i);
    ok(PlasticPressRecipes.plasticCostMb(i)==costs[i],"exact fluid cost "+i);
    for(DyeColor color:DyeColor.values()){
      ItemStack variant=PlasticPressRecipes.stack(i,new ItemStack(new DyeItem(color)));
      ok(variant.getCount()==yields[i],"yield independent of color");
    }
    if(PlasticPressRecipes.requiresObsidian(i)) {if(PlasticPressRecipes.acceptsDye(i))obsidian=i;else obsidianBag=i;}
    if(!PlasticPressRecipes.acceptsDye(i)&&!PlasticPressRecipes.requiresObsidian(i))bag=i;
  }
  ok(obsidian>=0&&bag>=0&&obsidianBag>=0,"special categories");
  ok(PlasticPressRecipes.stack(-1,ItemStack.EMPTY).isEmpty()&&PlasticPressRecipes.stack(22,new ItemStack(RED)).isEmpty(),"invalid IDs reject");
  for(Direction dir:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
    Rig a=new Rig(dir);
    ok(a.input.input()&&a.input.accepts(PLASTIC)&&!a.input.accepts(RAW),"fluid port rules");
    ok(a.dye.itemInputPort()&&a.additive.itemInputPort()&&a.output.productPort(),"item roles");
    ok(a.dye.insertProduct(new ItemStack(Items.OBSIDIAN),true).getCount()==1,"wrong top");
    ok(a.additive.insertProduct(new ItemStack(RED),true).getCount()==1,"wrong bottom");
    ok(a.output.insertProduct(new ItemStack(RED),true).getCount()==1,"no output insertion");
    ok(a.dye.insertProduct(new ItemStack(RED,3),false).isEmpty()&&a.dye.productStack().isEmpty(),"simulated insertion is pure");
    ok(a.dye.insertProduct(new ItemStack(RED,3),true).isEmpty()&&a.dye.productStack().getCount()==3,"real dye insertion");
    ok(a.dye.insertProduct(new ItemStack(BLUE),true).getCount()==1,"mixed dye rejected");
    ok(a.dye.extractProduct(1,true).isEmpty()&&a.dye.productStack().getCount()==3,"input pipe cannot extract");
    ok(a.additive.insertProduct(new ItemStack(Items.OBSIDIAN,2),true).isEmpty(),"valid additive");
    a.initial(B+1);ok(!a.motor.selectPressRecipe(100)&&a.motor.selectPressRecipe(0),"recipe select");
    a.ticks(T-1);
    ok(a.motor.progress()==T-1&&a.input.amount()==B+1&&a.motor.energy()==MJ&&a.dye.productStack().getCount()==3&&a.additive.productStack().getCount()==2&&a.output.productStack().isEmpty(),"no early debit");
    ok(a.motor.pressRenderProgress()==T-1&&a.motor.pressRenderStack().getItem()==PlasticPressRecipes.stack(0,new ItemStack(RED)).getItem(),"actual dyed preview");
    ok(a.level.syncs>=T/2&&a.level.syncs<=T,"bounded animation sync");
    a.tick();
    ok(a.motor.progress()==0&&a.input.amount()==1&&a.motor.energy()==0&&a.output.productStack().getCount()==yields[0]&&a.dye.productStack().getCount()==2&&a.additive.productStack().getCount()==2,"atomic colored batch ignores additive");
    ok(a.motor.pressRenderStack().isEmpty(),"preview cleared at finish");
    a.tick();a.assertIdle();ok(a.output.extractProduct(yields[0],false).getCount()==yields[0]&&a.output.productStack().getCount()==yields[0],"simulate output");
    ok(a.output.extractProduct(yields[0],true).getCount()==yields[0]&&a.output.productStack().isEmpty(),"extract output");

    Rig b=new Rig(dir);b.initial(B);b.motor.selectPressRecipe(obsidian);b.ticks(T);b.assertIdle();
    ok(b.input.amount()==B&&b.motor.energy()==MJ&&b.output.productStack().isEmpty(),"obsidian recipe missing additive");
    b.additive.insertProduct(new ItemStack(Items.OBSIDIAN),true);b.ticks(T);b.assertIdle();
    ok(b.additive.productStack().getCount()==1&&b.input.amount()==B&&b.motor.energy()==MJ,"one obsidian insufficient");
    b.additive.insertProduct(new ItemStack(Items.OBSIDIAN,2),true);b.ticks(T);
    ok(b.additive.productStack().getCount()==1&&b.output.productStack().getItem()==PlasticPressRecipes.stack(obsidian,ItemStack.EMPTY).getItem()&&b.output.productStack().getCount()==yields[obsidian],"uncolored obsidian output");
    ok(b.input.amount()==0&&b.motor.energy()==0,"obsidian debit");

    int bagBatch=costs[bag]*DistillerStorage.UNIT;
    Rig c=new Rig(dir);c.initial(bagBatch);c.motor.selectPressRecipe(bag);c.dye.insertProduct(new ItemStack(RED,2),true);c.ticks(T);
    ok(c.dye.productStack().getCount()==2&&c.output.productStack().getCount()==1&&c.output.productStack().getMaxStackSize()==1,"uncolored bag independent of dye");
    c.initial(bagBatch);c.ticks(T+20);c.assertIdle();ok(c.input.amount()==bagBatch&&c.motor.energy()==MJ,"nonstackable full output blocks debit");
    c.output.extractProduct(1,true);c.motor.selectPressRecipe(obsidianBag);
    c.input.insert(PLASTIC,2000*DistillerStorage.UNIT-bagBatch,true);
    c.additive.insertProduct(new ItemStack(Items.OBSIDIAN),true);c.ticks(T);c.assertIdle();
    ok(c.input.amount()==2000*DistillerStorage.UNIT&&c.additive.productStack().getCount()==1&&c.motor.energy()==MJ,"obsidian bag needs two obsidian");
    c.additive.insertProduct(new ItemStack(Items.OBSIDIAN),true);c.ticks(T);
    ok(c.additive.productStack().isEmpty()&&c.dye.productStack().getCount()==2&&c.output.productStack().getItem()==PlasticPressRecipes.stack(obsidianBag,ItemStack.EMPTY).getItem(),"obsidian bag");

    Rig d=new Rig(dir);d.initial(B);d.motor.selectPressRecipe(0);d.dye.insertProduct(new ItemStack(RED),true);d.ticks(70);
    d.dye.replaceProduct(new ItemStack(BLUE),true);d.tick();ok(d.motor.progress()==1&&d.motor.pressRenderStack().getItem()==PlasticPressRecipes.stack(0,new ItemStack(BLUE)).getItem(),"color change resets, updates preview");
    d.ticks(20);d.motor.selectPressRecipe(1);ok(d.motor.progress()==0&&d.motor.pressRenderStack().isEmpty(),"selection resets");
    d.ticks(55);d.level.broken=true;d.tick();d.assertIdle();ok(d.input.amount()==B&&d.motor.energy()==MJ&&d.dye.productStack().getCount()==1,"broken structure no debit");
    d.level.broken=false;d.ticks(25);d.level.unloaded.add(d.pos(9));d.tick();d.assertIdle();ok(d.input.amount()==B,"unloaded outlet no debit");

    Rig e=new Rig(dir);e.initial(B-1);e.motor.selectPressRecipe(0);e.ticks(T);e.assertIdle();
    e.input.insert(PLASTIC,1,true);e.output.replaceProduct(new ItemStack(new Item()),true);e.ticks(T);e.assertIdle();
    ok(e.input.amount()==B&&e.motor.energy()==MJ,"incompatible output blocks");
    ItemStack almost=PlasticPressRecipes.stack(0,ItemStack.EMPTY);almost.setCount(65-yields[0]);e.output.replaceProduct(almost,true);
    e.ticks(T);e.assertIdle();
    ok(e.input.amount()==B&&e.motor.energy()==MJ&&e.output.productStack().getCount()==65-yields[0],"one item too full blocks batch");
    e.output.extractProduct(1,true);
    e.ticks(T);ok(e.output.productStack().getCount()==64&&e.input.amount()==0,"exact output capacity");

    Rig f=new Rig(dir);f.initial(B);f.motor.selectPressRecipe(1);f.dye.insertProduct(new ItemStack(BLUE,2),true);f.ticks(75);
    Rig g=new Rig(dir);g.input.restore(f.input.savedFluid(),f.input.savedAmount(),f.input.savedEnergy());g.motor.restore(f.motor.savedFluid(),f.motor.savedAmount(),f.motor.savedEnergy());
    g.dye.restoreProduct(f.dye.savedProduct());g.motor.restoreProgress(f.motor.savedProgress());g.motor.restorePressRecipe(f.motor.savedPressRecipe(),f.motor.savedPressPreview());
    g.ticks(24);ok(g.motor.progress()==99&&g.output.productStack().isEmpty(),"retained selection and progress on reload");
    g.tick();ok(g.output.productStack().getItem()==PlasticPressRecipes.stack(1,new ItemStack(BLUE)).getItem()&&g.output.productStack().getCount()==yields[1]&&g.input.amount()==0&&g.dye.productStack().getCount()==1&&g.motor.energy()==0,"reload completes exactly once");
    for(int i=0;i<yields.length;i++){
      int amount=costs[i]*DistillerStorage.UNIT;
      Rig batch=new Rig(dir);batch.initial(amount-1);batch.motor.selectPressRecipe(i);
      if(PlasticPressRecipes.acceptsDye(i))batch.dye.insertProduct(new ItemStack(RED,2),true);
      int cost=PlasticPressRecipes.obsidianCost(i);
      if(cost>0)batch.additive.insertProduct(new ItemStack(Items.OBSIDIAN,cost),true);
      batch.ticks(T);batch.assertIdle();
      ok(batch.input.amount()==amount-1&&batch.motor.energy()==MJ&&batch.additive.productStack().getCount()==cost,
         "one native unit short prevents recipe "+i);
      batch.input.insert(PLASTIC,1,true);
      batch.ticks(T-1);
      ok(batch.output.productStack().isEmpty()&&batch.input.amount()==amount&&batch.motor.energy()==MJ,"no early debit recipe "+i);
      batch.tick();
      ok(batch.output.productStack().getCount()==yields[i]&&batch.input.amount()==0&&batch.motor.energy()==0,"exact output recipe "+i);
      ok(batch.additive.productStack().isEmpty(),"exact additive debit "+i);
      if(PlasticPressRecipes.acceptsDye(i))ok(batch.dye.productStack().getCount()==1,"single dye for batch");
    }
  }
  System.out.println("PLASTIC PRESS PASS "+checks+" JVM checks");
 }
}
