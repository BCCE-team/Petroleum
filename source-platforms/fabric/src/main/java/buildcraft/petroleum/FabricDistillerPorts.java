package buildcraft.petroleum;

import buildcraft.lib.compat.neoforge263.fluids.IFluidHandler.FluidAction;
import buildcraft.lib.internal.capabilities.IBCCapabilityProvider;
import buildcraft.lib.internal.mj.IMjConnector;
import buildcraft.lib.internal.mj.IMjReceiver;
import buildcraft.lib.internal.mj.MjCapabilities;
import buildcraft.lib.platform.capability.BlockCapability;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Sided native fluid storage and MJ capability for the formed machine. */
final class FabricDistillerPorts {
    private FabricDistillerPorts() {}

    static void register(Block block,Block cracker,Block polymerizer,Block press,Block purifier,Block vacuum) {
        var type = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                FabricBitumenPlatform.id("atmospheric_distiller_port"),
                FabricBlockEntityTypeBuilder.<AtmosphericDistillerPortEntity>create(FabricPortEntity::new, block, cracker,polymerizer,press,purifier,vacuum).build());
        AtmosphericDistillerPortEntity.setType(() -> type);
        FluidStorage.SIDED.registerForBlockEntity((port, side) ->
                !port.isRemoved() && AtmosphericDistillerBlock.isFluidPort(port.getBlockState(), side)
                        ? ((FabricPortEntity)port).tank : null, type);
        net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.registerForBlockEntity((port,side)->
                !port.isRemoved() && (AtmosphericDistillerBlock.isItemInput(port.getBlockState(),side)||AtmosphericDistillerBlock.isItemOutput(port.getBlockState(),side)
                    && (MachineLayout.of(port.getBlockState())==MachineLayout.PRESS||!port.productStack().isEmpty()))
                ? ((FabricPortEntity)port).products : null,type);
    }

    // BCCE Fabric pipes resolve their native MJ capability through this provider.
    private static final class FabricPortEntity extends AtmosphericDistillerPortEntity implements IBCCapabilityProvider {
        private final DistillerNativeTank tank=new DistillerNativeTank(this);
        private final PolymerizerNativeOutput products=new PolymerizerNativeOutput(this);
        private final IMjReceiver MJ_INPUT = new IMjReceiver() {
            @Override public boolean canConnect(IMjConnector other) { return true; }
            @Override public long getPowerRequested() { return energyCapacity()-energy(); }
            @Override public long receivePower(long offered, FluidAction action) { return offered-receive(offered,action.execute()); }
            @Override public boolean canReceive() { return available(); }
        };

        FabricPortEntity(BlockPos pos, BlockState state) { super(pos, state); }

        @Override public <T> T getCapability(BlockCapability<T, Direction> capability, Direction side) {
            if ((capability == MjCapabilities.CAP_CONNECTOR || capability == MjCapabilities.CAP_RECEIVER)
                    && mjPort(side).isPresent()) return capability.type().cast(MJ_INPUT);
            return null;
        }
    }
}
