package buildcraft.petroleum;

import buildcraft.lib.internal.mj.IMjConnector;
import buildcraft.lib.internal.mj.IMjReceiver;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Buffered input for the legacy BCCE power pipe receiver. */
final class NeoDistillerMjReceiver implements IMjReceiver {
    private final AtmosphericDistillerPortEntity port;
    NeoDistillerMjReceiver(AtmosphericDistillerPortEntity port){this.port=port;}

    @Override public boolean canConnect(IMjConnector other) { return true; }
    @Override public long getPowerRequested() { return DistillerStorage.MJ_CAPACITY-port.energy(); }
    @Override public long receivePower(long offered, FluidAction action) { return offered-port.receive(offered,action.execute()); }
    @Override public boolean canReceive() { return port.available(); }
}
