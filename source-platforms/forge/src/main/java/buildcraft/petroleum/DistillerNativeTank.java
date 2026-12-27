package buildcraft.petroleum;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
final class DistillerNativeTank implements IFluidHandler {
    private final AtmosphericDistillerPortEntity port;
    DistillerNativeTank(AtmosphericDistillerPortEntity port){this.port=port;}
    public int getTanks(){return 1;}
    public FluidStack getFluidInTank(int i){return i==0 && port.amount()>0?new FluidStack(port.fluid(),port.amount()/DistillerStorage.UNIT):FluidStack.EMPTY;}
    public int getTankCapacity(int i){return i==0?DistillerStorage.CAPACITY_MB:0;}
    public boolean isFluidValid(int i,FluidStack s){return i==0 && !s.isEmpty() && (s.getTag()==null || s.getTag().isEmpty()) && port.accepts(s.getFluid());}
    public int fill(FluidStack s,FluidAction action){if(!isFluidValid(0,s))return 0;
        int n=port.insert(s.getFluid(),Math.min(s.getAmount(),DistillerStorage.CAPACITY_MB)*DistillerStorage.UNIT,false)/DistillerStorage.UNIT;
        if(action.execute())port.insert(s.getFluid(),n*DistillerStorage.UNIT,true);return n;}
    public FluidStack drain(FluidStack s,FluidAction action){return s.isEmpty() || !(s.getTag()==null || s.getTag().isEmpty()) || s.getFluid()!=port.fluid()?FluidStack.EMPTY:drain(s.getAmount(),action);}
    public FluidStack drain(int n,FluidAction action){if(!port.canExtractExternally() || n<=0)return FluidStack.EMPTY;Fluid f=port.fluid();
        int a=port.extract(f,Math.min(n,DistillerStorage.CAPACITY_MB)*DistillerStorage.UNIT,false)/DistillerStorage.UNIT;
        if(a==0)return FluidStack.EMPTY;if(action.execute())port.extract(f,a*DistillerStorage.UNIT,true);return new FluidStack(f,a);}
}
