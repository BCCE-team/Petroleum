package buildcraft.petroleum;

import java.util.function.Supplier;
import buildcraft.lib.internal.mj.IMjReceiver;
import buildcraft.lib.internal.mj.MjCapabilities;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sided native fluid storage and MJ capability for the formed machine. */
final class NeoDistillerPorts {
    private static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Petroleum.ID);
    private NeoDistillerPorts() {}

    // BCCE's native power pipes still query the legacy connector and receiver capabilities.


    static void register(IEventBus bus, Supplier<? extends Block> block, Supplier<? extends Block> cracker, Supplier<? extends Block> polymerizer, Supplier<? extends Block> press, Supplier<? extends Block> purifier,Supplier<? extends Block> vacuum) {
        var portType = TYPES.register("atmospheric_distiller_port", () ->
                BlockEntityType.Builder.<AtmosphericDistillerPortEntity>of(NeoPortEntity::new, block.get(),cracker.get(),polymerizer.get(),press.get(),purifier.get(),vacuum.get()).build(null));
        AtmosphericDistillerPortEntity.setType(portType);
        TYPES.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK, portType.get(), (port, side) ->
                        !port.isRemoved() && AtmosphericDistillerBlock.isFluidPort(port.getBlockState(), side)
                                ? ((NeoPortEntity)port).tank : null);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, portType.get(), (port,side)->
                    !port.isRemoved() && (AtmosphericDistillerBlock.isItemInput(port.getBlockState(),side)||AtmosphericDistillerBlock.isItemOutput(port.getBlockState(),side)
                    && (MachineLayout.of(port.getBlockState())==MachineLayout.PRESS||!port.productStack().isEmpty()))
                    ? ((NeoPortEntity)port).products : null);
            event.registerBlockEntity(MjCapabilities.CAP_CONNECTOR, portType.get(), (port, side) ->
                    port.mjPort(side).isPresent() ? ((NeoPortEntity)port).mj : null);
            event.registerBlockEntity(MjCapabilities.CAP_RECEIVER, portType.get(), (port, side) ->
                    port.mjPort(side).isPresent() ? ((NeoPortEntity)port).mj : null);
        });
    }
    private static final class NeoPortEntity extends AtmosphericDistillerPortEntity {
        final DistillerNativeTank tank=new DistillerNativeTank(this);
        final net.neoforged.neoforge.items.IItemHandler products=buildcraft.lib.platform.storage.StorageAdapters.toNativeItems(new PolymerizerOutput(this));
        final IMjReceiver mj=new NeoDistillerMjReceiver(this);
        NeoPortEntity(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state){super(pos,state);}
    }
}
