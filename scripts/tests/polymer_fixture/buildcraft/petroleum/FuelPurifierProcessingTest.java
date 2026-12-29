package buildcraft.petroleum;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;

/** Runs the actual machine processing and storage implementation, without a Minecraft server. */
final class FuelPurifierProcessingTest {
 static final int U=DistillerStorage.UNIT,B=1000*U,C=DistillerStorage.CAPACITY,T=FuelPurifierProcessing.TICKS;
 static final long MJ=FuelPurifierProcessing.COST;
 static int checks;
 static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
 static void eq(int n,int expected,String m){ok(n==expected,m+": "+n+" != "+expected);}
 static Fluid fluid(String id){return DistillerRegistry.fluid(Petroleum.ID+":"+id);}
 static final Fluid AI92=fluid("ai_92"),AI95=fluid("ai_95"),AI92E3=fluid("ai_92_euro_3"),AI95E3=fluid("ai_95_euro_3");
 static final Item SULFUR=FuelPurifierContent.sulfur();

 // Independent recipe expectations from the requested table; do not generate from production.
 static final String[][] EXPECTED={
    {"ai_92","ai_92_euro_3","950","2"},{"ai_92_euro_3","ai_92_euro_5","980","1"},
    {"ai_95","ai_95_euro_3","950","2"},{"ai_95_euro_3","ai_95_euro_5","980","1"},
    {"ai_98","ai_98_euro_3","950","2"},{"ai_98_euro_3","ai_98_euro_5","980","1"},
    {"gas_oil","diesel","950","2"},{"diesel","diesel_euro_3","950","3"},{"diesel_euro_3","diesel_euro_5","980","1"},
    {"kerosene_fraction","kerosene","950","1"},{"kerosene","cleaned_kerosene","950","1"},{"cleaned_kerosene","deep_cleaned_kerosene","980","1"}
 };

 static final class Rig {
    final ServerLevel level=new ServerLevel();
    final Direction facing; final BlockPos origin=new BlockPos(-29,72,17);
    final MachineLayout layout=MachineLayout.PURIFIER;
    final AtmosphericDistillerBlock block=new AtmosphericDistillerBlock(layout);
    final AtmosphericDistillerPortEntity motor,input,output;
    Rig(Direction d){facing=d;motor=make(layout.energyPart);input=make(layout.inputPart);output=make(FuelPurifierProcessing.OUTPUT_PART);
        for(int p:layout.terminalParts)level.states.put(pos(p),new BlockState(block).setValue(AtmosphericDistillerBlock.PART,p)
                    .setValue(AtmosphericDistillerBlock.FACING,d).setValue(AtmosphericDistillerBlock.LIT,false));}
    BlockPos pos(int part){return origin.offset(layout.offset(part,facing));}
    AtmosphericDistillerPortEntity make(int part){
        var s=new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,facing);
        var p=new AtmosphericDistillerPortEntity(pos(part),s);p.level=level;level.states.put(pos(part),s);level.entities.put(pos(part),p);return p;
    }
    void tick(){FuelPurifierProcessing.tick(level,pos(layout.energyPart),motor.getBlockState(),motor);}
    void ticks(int n){while(n-->0)tick();}
    void initial(Fluid feed,int amount,long energy){eq(input.insert(feed,amount,true),amount,"valid feed");ok(motor.receive(energy,true)==energy,"valid power");}
    boolean lit(){return level.getBlockState(pos(17)).getValue(AtmosphericDistillerBlock.LIT);}
    void preflightPreserves(int feed,int product,int sulfur,long power){
        eq(input.amount(),feed,"feed not consumed");eq(output.amount(),product,"fluid product not changed");
        eq(output.productStack().getCount(),sulfur,"sulfur not changed");ok(motor.energy()==power,"energy not consumed");
    }
 }
 public static void main(String[] args) {
    var layout=MachineLayout.PURIFIER;
    ok(layout.width==5&&layout.depth==3&&layout.height==3&&layout.count==45,"exact dimensions");
    ok(layout.energyPart==12&&layout.inputPart==5&&layout.isTerminalPart(17),"exact energy, feed, terminal");
    ok(layout.energySide()==Direction.SOUTH&&layout.fluidSide(5)==Direction.WEST&&layout.fluidSide(9)==Direction.EAST,"correct native sided ports");
    Set<String> feeds=new HashSet<>();
    eq(FuelPurifierProcessing.recipes().size(),EXPECTED.length,"recipe count");
    for(String[] row:EXPECTED){
        ok(feeds.add(row[0]),"unique source");
        var recipe=FuelPurifierProcessing.recipe(PetroleumFraction.byId(row[0]));
        ok(recipe!=null&&recipe.output().id.equals(row[1])&&recipe.outputMb()==Integer.parseInt(row[2])&&recipe.sulfur()==Integer.parseInt(row[3]),"exact recipe "+row[0]);
    }
    for(var f:PetroleumFraction.values())ok(FuelPurifierProcessing.acceptsFeed(fluid(f.id))==feeds.contains(f.id),"exact input filter "+f.id);
    for(String id:List.of("ai_92_euro_3","ai_92_euro_5","ai_95_euro_3","ai_98_euro_5","diesel","diesel_euro_3","kerosene","cleaned_kerosene"))
        ok(!CrackingUnitProcessing.acceptsFeed(fluid(id)),"new fuel grade cannot enter cracker "+id);
    ok(!FuelPurifierProcessing.acceptsFeed(Fluids.EMPTY),"empty rejected");
    for(Direction dir:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
        Set<BlockPos> coords=new HashSet<>();
        for(int i=0;i<layout.count;i++){
            BlockPos p=layout.offset(i,dir);
            ok(coords.add(p),"distinct rotated part "+dir+"/"+i);
            ok(layout.originOf(p,i,dir).equals(new BlockPos(0,0,0)),"inverse rotation "+i);
            ok(layout.itemSide(i)==null&&layout.itemInputSide(i)==null,"no third physical item port");
        }
        for(String[] row:EXPECTED){
            Fluid feed=fluid(row[0]),product=fluid(row[1]);int volume=Integer.parseInt(row[2])*U,sulfur=Integer.parseInt(row[3]);
            Rig b=new Rig(dir);
            ok(b.input.input()&&!b.output.input()&&b.output.productPort()&&!b.input.productPort(),"role assignment");
            eq(b.output.insert(feed,B,true),0,"fluid product cannot insert");
            ok(!b.output.itemPortAccepts(new ItemStack(SULFUR))&&b.output.insertProduct(new ItemStack(SULFUR),true).getCount()==1,"sulfur slot output only");
            b.initial(feed,B-1,MJ);b.ticks(T+20);b.preflightPreserves(B-1,0,0,MJ);ok(b.motor.progress()==0&&!b.lit(),"one droplet short");
            b.input.insert(feed,1,true);
            b.output.replaceContents(product,C-volume+1,true);b.ticks(T+1);b.preflightPreserves(B,C-volume+1,0,MJ);
            b.output.extract(product,1,true);
            b.output.replaceProduct(new ItemStack(SULFUR,65-sulfur),true);b.ticks(T+1);b.preflightPreserves(B,C-volume,65-sulfur,MJ);
            b.output.extractProduct(1,true);
            b.ticks(T-1);b.preflightPreserves(B,C-volume,64-sulfur,MJ);ok(b.motor.progress()==T-1&&b.lit(),"complete preflight before any debit");
            b.tick();ok(b.lit(),"completion still active");
            ok(b.input.amount()==0&&b.input.fluid()==Fluids.EMPTY&&b.motor.energy()==0&&b.motor.progress()==0,"exact feed and energy debit");
            ok(b.output.amount()==C&&b.output.fluid()==product&&b.output.productStack().is(SULFUR)&&b.output.productStack().getCount()==64,"exact product and sulfur capacity");
            b.ticks(T+10);ok(!b.lit()&&b.output.amount()==C&&b.output.productStack().getCount()==64,"no free repeats");
            ok(b.output.extractProduct(64,false).getCount()==64&&b.output.productStack().getCount()==64,"sulfur simulation no debit");
            ok(b.output.extractProduct(64,true).getCount()==64&&b.output.productStack().isEmpty(),"sulfur collection");
        }

        Rig switcher=new Rig(dir);switcher.initial(AI92,B,MJ);switcher.ticks(150);
        switcher.input.extract(AI92,B,true);switcher.input.insert(AI95,B,true);switcher.tick();
        eq(switcher.motor.progress(),1,"changed feed resets batch");
        switcher.ticks(50);switcher.input.extract(AI95,B,true);switcher.tick();
        ok(switcher.motor.progress()==0&&!switcher.lit()&&switcher.motor.energy()==MJ,"empty feed resets without loss");

        Rig paused=new Rig(dir);paused.initial(AI92,B,MJ-1);paused.ticks(T);ok(paused.motor.progress()==0&&!paused.lit(),"underpowered");
        paused.motor.receive(1,true);paused.ticks(80);
        paused.level.broken=true;paused.ticks(T);paused.preflightPreserves(B,0,0,MJ);ok(!paused.lit(),"damaged structure stalls");
        paused.level.broken=false;paused.level.unloaded.add(paused.pos(9));paused.ticks(T);paused.preflightPreserves(B,0,0,MJ);ok(!paused.lit(),"unloaded port stalls");
        paused.level.unloaded.clear();paused.output.replaceContents(AI95E3,1,true);paused.ticks(T);paused.preflightPreserves(B,1,0,MJ);ok(!paused.lit(),"incompatible fluid stalls");
        eq(paused.motor.progress(),80,"paused progress retained");
        paused.output.replaceContents(AI92E3,33,true);paused.output.replaceProduct(new ItemStack(SULFUR,5),true);

        Rig restored=new Rig(dir);
        restored.input.restore(paused.input.savedFluid(),paused.input.savedAmount(),paused.input.savedEnergy());
        restored.output.restore(paused.output.savedFluid(),paused.output.savedAmount(),paused.output.savedEnergy());
        restored.output.restoreProduct(paused.output.savedProduct());
        restored.motor.restore(paused.motor.savedFluid(),paused.motor.savedAmount(),paused.motor.savedEnergy());
        restored.motor.restoreProgress(paused.motor.savedProgress());restored.motor.restoreCrackingBatch(paused.motor.savedCrackingBatch());
        ok(restored.motor.progress()==80&&restored.output.productStack().getCount()==5,"saved sulfur and feed marker retained");
        restored.ticks(T-81);restored.preflightPreserves(B,33,5,MJ);restored.tick();
        ok(restored.input.amount()==0&&restored.output.fluid()==AI92E3&&restored.output.amount()==950*U+33
                &&restored.output.productStack().getCount()==7&&restored.motor.energy()==0,"reload completes exactly once");
        restored.ticks(T+20);ok(restored.output.productStack().getCount()==7,"no reload duplicates");
        restored.output.restoreProduct(new ItemStack(new Item()));ok(restored.output.productStack().isEmpty(),"non-sulfur persistence rejected");
        restored.motor.restoreProgress(100);restored.motor.restoreCrackingBatch("naphtha");
        ok(restored.motor.progress()==0,"invalid saved feed cleared");
    }
    System.out.println("FUEL PURIFIER PASS "+checks+" JVM checks");
 }
}
