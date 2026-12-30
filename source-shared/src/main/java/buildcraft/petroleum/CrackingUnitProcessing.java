package buildcraft.petroleum;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** Two mutually exclusive processing catalogs, with atomic resource consumption at completion. */
final class CrackingUnitProcessing {
    static final int TICKS=DistillerProcessing.TICKS;
    static final long COST=DistillerProcessing.COST; // initial balance: 800 MJ / 1 bucket / 200 ticks
    // Input (front), primary output (east), secondary output (rear).
    static final int[] TANK_PARTS={3,11,21};
    record Recipe(PetroleumFraction feed,PetroleumFraction primary,int primaryMb,PetroleumFraction secondary,int secondaryMb) {
        Recipe{
            if(feed==null||primary==null||primaryMb<=0||secondaryMb<0||(long)primaryMb+secondaryMb>DistillerStorage.CAPACITY_MB
                    ||(secondary==null)!=(secondaryMb==0))throw new IllegalArgumentException("Invalid cracking recipe");
        }
    }
    private static final List<Recipe> FUEL_RECIPES=List.of(
            new Recipe(PetroleumFraction.NAPHTHA,PetroleumFraction.AI_92,800,PetroleumFraction.PETROLEUM_GAS,200),
            new Recipe(PetroleumFraction.AI_92,PetroleumFraction.AI_95,1000,null,0),
            new Recipe(PetroleumFraction.AI_95,PetroleumFraction.AI_98,1000,null,0),
            new Recipe(PetroleumFraction.VACUUM_GAS_OIL,PetroleumFraction.NAPHTHA,600,PetroleumFraction.GAS_OIL,400),
            new Recipe(PetroleumFraction.GAS_OIL,PetroleumFraction.NAPHTHA,700,PetroleumFraction.PETROLEUM_GAS,300));
    private static final List<Recipe> POLYMER_RECIPES=List.of(
            new Recipe(PetroleumFraction.PETROLEUM_GAS,PetroleumFraction.POLYMER_FEEDSTOCK,1000,null,0),
            new Recipe(PetroleumFraction.NAPHTHA,PetroleumFraction.POLYMER_FEEDSTOCK,2000,null,0));

    static List<Recipe> recipes(CrackingMode mode){
        return switch(mode){
            case FUEL -> FUEL_RECIPES;
            case POLYMER_FEEDSTOCK -> POLYMER_RECIPES;
        };
    }

    private CrackingUnitProcessing(){}
    static AtmosphericDistillerPortEntity port(Level level,BlockPos origin,Direction facing,int part){
        return DistillerProcessing.port(level,origin,facing,MachineLayout.CRACKER,part);
    }

    static Recipe recipe(CrackingMode mode,Fluid fluid){
        PetroleumFraction feed=PetroleumFraction.byFluidId(DistillerRegistry.name(fluid));
        for(Recipe r:recipes(mode))if(r.feed()==feed)return r;
        return null;
    }

    static boolean acceptsFeed(Fluid fluid){
        PetroleumFraction feed=PetroleumFraction.byFluidId(DistillerRegistry.name(fluid));
        // Preserve the existing five fraction inlet contract, and allow the new
        // intermediate grades on either mode. Unsupported feeds remain idle.
        if(feed==null||feed==PetroleumFraction.POLYMER_FEEDSTOCK||feed==PetroleumFraction.AI_98||feed==PetroleumFraction.LIQUID_PLASTIC)return false;
        return switch(feed){
            case PETROLEUM_GAS,NAPHTHA,KEROSENE_FRACTION,GAS_OIL,MAZUT,AI_92,AI_95,VACUUM_GAS_OIL -> true;
            default -> false;
        };
    }

    private static Fluid registered(PetroleumFraction fraction){
        String id=Petroleum.ID+":"+fraction.id;
        Fluid f=DistillerRegistry.fluid(id);
        return f!=null&&f!=Fluids.EMPTY&&id.equals(DistillerRegistry.name(f))?f:Fluids.EMPTY;
    }

    static void tick(ServerLevel level,BlockPos position,BlockState state,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.CRACKER;
        if(!controller.available() || controller.getLevel()!=level || MachineLayout.of(state)!=layout
                || state.getValue(AtmosphericDistillerBlock.PART)!=layout.energyPart)return;
        Direction facing=state.getValue(AtmosphericDistillerBlock.FACING);
        BlockPos origin=layout.originOf(position,layout.energyPart,facing);
        if(port(level,origin,facing,layout.energyPart)!=controller)return;
        DistillerProcessing.terminal(level,origin,facing,layout,process(level,origin,facing,controller));
    }

    private static boolean process(ServerLevel level,BlockPos origin,Direction facing,AtmosphericDistillerPortEntity controller){
        MachineLayout layout=MachineLayout.CRACKER;
        var input=port(level,origin,facing,TANK_PARTS[0]);
        if(input==null)return false;
        Recipe r=recipe(controller.crackingMode(),input.fluid());
        if(r==null){controller.resetProgress();return false;}
        // A different feed cannot inherit progress from the previous batch.
        controller.prepareCrackingBatch(r.feed().id);
        int in=1000*DistillerStorage.UNIT, first=r.primaryMb()*DistillerStorage.UNIT, second=r.secondaryMb()*DistillerStorage.UNIT;
        if(controller.energy()<COST||!input.accepts(input.fluid())||input.amount()<in)return false;
        var a=port(level,origin,facing,TANK_PARTS[1]);
        var b=port(level,origin,facing,TANK_PARTS[2]);
        Fluid one=registered(r.primary()),two=second==0?Fluids.EMPTY:registered(r.secondary());
        if(a==null||b==null||one==Fluids.EMPTY||a.produce(one,first,false)!=first
                ||(second>0&&(two==Fluids.EMPTY||b.produce(two,second,false)!=second))
                ||!DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(layout,origin,facing)))return false;
        if(controller.progress()+1<TICKS){controller.advanceProgress();return true;}
        // Commit the entire batch before sending change notifications. A recipe
        // without a byproduct leaves the secondary tank entirely unchanged.
        input.replaceContents(input.fluid(),input.amount()-in,false);
        a.replaceContents(one,a.amount()+first,false);
        if(second>0)b.replaceContents(two,b.amount()+second,false);
        controller.finishBatch(COST);input.setChanged();a.setChanged();if(second>0)b.setChanged();controller.setChanged();
        return true;
    }
}
