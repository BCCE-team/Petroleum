package buildcraft.petroleum;

import buildcraft.lib.internal.mj.IMjConnector;
import buildcraft.lib.internal.mj.IMjReceiver;
import buildcraft.lib.internal.mj.MjCapabilities;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

/** Sided native fluid storage and MJ capability for the formed machine. */
final class ForgeDistillerPorts {
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Petroleum.ID);
    private ForgeDistillerPorts() {}

    // BCCE's native power pipes still query the legacy connector and receiver capabilities.
    private static IMjReceiver mjInput(AtmosphericDistillerPortEntity port) { return new IMjReceiver() {
        @Override public boolean canConnect(IMjConnector other) { return true; }
        @Override public long getPowerRequested() { return port.energyCapacity()-port.energy(); }
        @Override public long receivePower(long offered, IFluidHandler.FluidAction action) { return offered-port.receive(offered,action.execute()); }
        @Override public boolean canReceive() { return port.available(); }
    }; }

    static void register(IEventBus bus, Supplier<? extends Block> block, Supplier<? extends Block> cracker, Supplier<? extends Block> polymerizer, Supplier<? extends Block> press, Supplier<? extends Block> purifier,Supplier<? extends Block> vacuum) {
        var portType = TYPES.register("atmospheric_distiller_port", () ->
                BlockEntityType.Builder.of(AtmosphericDistillerPortEntity::new, block.get(), cracker.get(),polymerizer.get(),press.get(),purifier.get(),vacuum.get()).build(null));
        AtmosphericDistillerPortEntity.setType(portType);
        TYPES.register(bus);
        MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ForgeDistillerPorts::attach);
    }

    private static void attach(AttachCapabilitiesEvent<BlockEntity> event) {
        if (!(event.getObject() instanceof AtmosphericDistillerPortEntity port)) return;
        var provider = new PortProvider(port);
        event.addCapability(new ResourceLocation(Petroleum.ID, "atmospheric_distiller_fluid_port"), provider);
        event.addListener(provider::invalidate);
    }

    private static final class PortProvider implements ICapabilityProvider {
        private final AtmosphericDistillerPortEntity port;
        private LazyOptional<IFluidHandler> endpoint;
        private LazyOptional<IMjReceiver> mj;
        private LazyOptional<net.minecraftforge.items.IItemHandler> products;

        PortProvider(AtmosphericDistillerPortEntity port) {
            this.port = port;
            endpoint=LazyOptional.of(() -> new DistillerNativeTank(port));
            mj=LazyOptional.of(() -> mjInput(port));
            products=LazyOptional.of(() -> buildcraft.lib.platform.storage.StorageAdapters.toNativeItems(new PolymerizerOutput(port)));
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            if (port.isRemoved()) return LazyOptional.empty();
            if(cap==ForgeCapabilities.ITEM_HANDLER && (AtmosphericDistillerBlock.isItemInput(port.getBlockState(),side)||AtmosphericDistillerBlock.isItemOutput(port.getBlockState(),side)
                    && (MachineLayout.of(port.getBlockState())==MachineLayout.PRESS||!port.productStack().isEmpty()))){
                if(!products.isPresent())products=LazyOptional.of(()->buildcraft.lib.platform.storage.StorageAdapters.toNativeItems(new PolymerizerOutput(port)));
                return products.cast();
            }
            if ((cap == MjCapabilities.CAP_CONNECTOR || cap == MjCapabilities.CAP_RECEIVER)
                    && AtmosphericDistillerBlock.isEnergyPort(port.getBlockState(), side)) {
                if (!mj.isPresent()) mj = LazyOptional.of(() -> mjInput(port));
                return mj.cast();
            }
            if (cap != ForgeCapabilities.FLUID_HANDLER
                    || !AtmosphericDistillerBlock.isFluidPort(port.getBlockState(), side)) return LazyOptional.empty();
            // Forge permits a block entity's capability dispatcher to be revived.
            // Never hand out an already-invalidated optional in that case.
            if (!endpoint.isPresent()) endpoint = LazyOptional.of(() -> new DistillerNativeTank(port));
            return endpoint.cast();
        }

        void invalidate() {
            endpoint.invalidate();
            mj.invalidate();
            products.invalidate();
        }
    }
}
