package buildcraft.petroleum;

import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;

final class CrackingBalanceTest {
    static final int U=DistillerStorage.UNIT,B=1000*U,C=DistillerStorage.CAPACITY,T=CrackingUnitProcessing.TICKS;
    static final long MJ=CrackingUnitProcessing.COST;
    static int checks;
    static void ok(boolean b,String m){checks++;if(!b)throw new AssertionError(m);}
    static Fluid fluid(PetroleumFraction f){return DistillerRegistry.fluid(Petroleum.ID+":"+f.id);}
    static final Fluid NAPHTHA=fluid(PetroleumFraction.NAPHTHA),FEED=fluid(PetroleumFraction.POLYMER_FEEDSTOCK),GAS=fluid(PetroleumFraction.PETROLEUM_GAS);

    static final class Rig {
        final ServerLevel level=new ServerLevel();
        final Direction facing;
        final BlockPos origin=new BlockPos(-29,72,17);
        final MachineLayout layout=MachineLayout.CRACKER;
        final AtmosphericDistillerBlock block=new AtmosphericDistillerBlock(layout);
        final AtmosphericDistillerPortEntity motor,input,primary,secondary;
        Rig(Direction d){facing=d;motor=make(layout.energyPart);input=make(3);primary=make(11);secondary=make(CrackingUnitProcessing.TANK_PARTS[2]);
            for(int part:layout.terminalParts)level.states.put(pos(part),new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,d).setValue(AtmosphericDistillerBlock.LIT,false));
        }
        BlockPos pos(int part){return origin.offset(layout.offset(part,facing));}
        AtmosphericDistillerPortEntity make(int part){
            var s=new BlockState(block).setValue(AtmosphericDistillerBlock.PART,part).setValue(AtmosphericDistillerBlock.FACING,facing);
            var p=new AtmosphericDistillerPortEntity(pos(part),s);p.level=level;level.states.put(pos(part),s);level.entities.put(pos(part),p);return p;
        }
        void tick(){CrackingUnitProcessing.tick(level,pos(layout.energyPart),motor.getBlockState(),motor);}
        void ticks(int n){while(n-->0)tick();}
        void initial(CrackingMode mode,Fluid in,int amount){motor.selectCrackingMode(mode);input.insert(in,amount,true);motor.receive(MJ,true);}
    }

    public static void main(String[] args){
        for(Direction dir:new Direction[]{Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST}){
            Rig topology=new Rig(dir);
            ok(topology.layout.width==6&&topology.layout.depth==4&&topology.layout.height==6&&topology.layout.count==144,"new footprint and cost");
            ok(topology.layout.energyPart==6&&topology.layout.inputPart==3&&topology.layout.isTerminalPart(25)&&!topology.layout.isTerminalPart(37),"new terminal");
            ok(topology.layout.fluidSide(3)==Direction.NORTH&&topology.layout.fluidSide(11)==Direction.EAST&&topology.layout.fluidSide(21)==Direction.SOUTH&&topology.layout.fluidSide(15)==null,"new port topology");
            java.util.Set<BlockPos> cells=new java.util.HashSet<>();
            for(int i=0;i<topology.layout.count;i++){
                BlockPos world=topology.pos(i);
                ok(cells.add(world)&&topology.layout.contains(topology.origin,world,dir),"unique contained block");
                ok(topology.layout.originOf(world,i,dir).equals(topology.origin),"inverse offset");
            }
            ok(cells.size()==144,"all assembled parts");
            ok(topology.layout.worldWidth(dir)*topology.layout.worldDepth(dir)==24,"rotated footprint");
            Rig a=new Rig(dir);a.initial(CrackingMode.POLYMER_FEEDSTOCK,NAPHTHA,B+1);
            a.secondary.replaceContents(GAS,C,true);a.primary.replaceContents(FEED,C-2*B+1,true);
            a.ticks(T+20);
            ok(a.motor.progress()==0&&a.motor.energy()==MJ&&a.input.amount()==B+1&&a.primary.amount()==C-2*B+1,"one droplet too full blocks entire batch");
            a.primary.extract(FEED,1,true);a.ticks(T-1);
            ok(a.motor.progress()==T-1&&a.motor.energy()==MJ&&a.input.amount()==B+1&&a.primary.amount()==C-2*B,"no early debit");
            a.tick();
            ok(a.input.amount()==1&&a.primary.amount()==C&&a.secondary.amount()==C&&a.motor.energy()==0,"2 buckets of polymer, no secondary output");
            a.ticks(T+20);
            ok(a.primary.amount()==C&&a.input.amount()==1,"no free repeats");

            for(CrackingMode mode:CrackingMode.values())for(var recipe:CrackingUnitProcessing.recipes(mode)){
                Rig r=new Rig(dir);r.initial(mode,fluid(recipe.feed()),B);
                r.ticks(T);
                ok(r.input.amount()==0&&r.motor.energy()==0,"exact debit");
                ok(r.primary.fluid()==fluid(recipe.primary())&&r.primary.amount()==recipe.primaryMb()*U,"primary product");
                ok(r.secondary.amount()==recipe.secondaryMb()*U,"secondary quantity");
                ok(r.secondary.fluid()==(recipe.secondary()==null?Fluids.EMPTY:fluid(recipe.secondary())),"secondary product");
            }
        }
        System.out.println("CRACKING BALANCE PASS "+checks+" JVM checks");
    }
}
