package buildcraft.petroleum;

import java.util.Set;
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
                new BlockEntityType<AtmosphericDistillerPortEntity>(NeoPortEntity::new, Set.of(block.get(),cracker.get(),polymerizer.get(),press.get(),purifier.get(),vacuum.get())));
        AtmosphericDistillerPortEntity.setType(portType);
        TYPES.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(
                Capabilities.Fluid.BLOCK, portType.get(), (port, side) ->
                        !port.isRemoved() && AtmosphericDistillerBlock.isFluidPort(port.getBlockState(), side)
                                ? ((NeoPortEntity)port).tank : null);
            event.registerBlockEntity(Capabilities.Item.BLOCK, portType.get(), (port,side)->
                    !port.isRemoved() && (AtmosphericDistillerBlock.isItemInput(port.getBlockState(),side)||AtmosphericDistillerBlock.isItemOutput(port.getBlockState(),side)
                    && (MachineLayout.of(port.getBlockState())==MachineLayout.PRESS||!port.productStack().isEmpty()))
                    ? ((NeoPortEntity)port).products : null);
            event.registerBlockEntity(MjCapabilities.CAP_CONNECTOR, portType.get(), (port, side) ->
                    port.mjPort(side).isPresent() ? ((NeoPortEntity)port).mj : null);
            event.registerBlockEntity(MjCapabilities.CAP_RECEIVER, portType.get(), (port, side) ->
                    port.mjPort(side).isPresent() ? ((NeoPortEntity)port).mj : null);
        });
    }
    private static final class PolymerizerNativeOutput extends net.neoforged.neoforge.transfer.transaction.SnapshotJournal<net.minecraft.world.item.ItemStack>
            implements net.neoforged.neoforge.transfer.ResourceHandler<net.neoforged.neoforge.transfer.item.ItemResource> {
        private final AtmosphericDistillerPortEntity port;
        PolymerizerNativeOutput(AtmosphericDistillerPortEntity port){this.port=port;}
        protected net.minecraft.world.item.ItemStack createSnapshot(){return port.productStack();}
        protected void revertToSnapshot(net.minecraft.world.item.ItemStack stack){port.replaceProduct(stack,false);}
        protected void onRootCommit(net.minecraft.world.item.ItemStack stack){port.setChanged();}
        public int size(){return 1;}
        public net.neoforged.neoforge.transfer.item.ItemResource getResource(int i){return i==0?net.neoforged.neoforge.transfer.item.ItemResource.of(port.productStack()):net.neoforged.neoforge.transfer.item.ItemResource.EMPTY;}
        public long getAmountAsLong(int i){return i==0?port.productStack().getCount():0;}
        public long getCapacityAsLong(int i,net.neoforged.neoforge.transfer.item.ItemResource resource){return i==0?(resource.isEmpty()?64:resource.toStack(1).getMaxStackSize()):0;}
        public boolean isValid(int i,net.neoforged.neoforge.transfer.item.ItemResource resource){return i==0&&!resource.isEmpty()&&port.itemPortAccepts(resource.toStack(1));}
        public int insert(int i,net.neoforged.neoforge.transfer.item.ItemResource resource,int n,net.neoforged.neoforge.transfer.transaction.TransactionContext tx){
            if(i!=0||n<=0||!isValid(i,resource))return 0;
            int request=Math.min(n,resource.toStack(1).getMaxStackSize());
            var stack=resource.toStack(request);
            int accepted=request-port.insertProduct(stack,false).getCount();
            if(accepted<=0)return 0;
            if(tx!=null){updateSnapshots(tx);var next=resource.toStack(port.productStack().getCount()+accepted);port.replaceProduct(next,false);}
            return accepted;
        }
        public int extract(int i,net.neoforged.neoforge.transfer.item.ItemResource resource,int n,net.neoforged.neoforge.transfer.transaction.TransactionContext tx){
            if(i!=0||n<=0||resource.isEmpty()||!resource.equals(getResource(i)))return 0;
            var result=port.extractProduct(n,false);if(result.isEmpty())return 0;
            if(tx!=null){updateSnapshots(tx);var rest=port.productStack();rest.shrink(result.getCount());port.replaceProduct(rest,false);}
            return result.getCount();
        }
    }
    private static final class NeoPortEntity extends AtmosphericDistillerPortEntity {
        final DistillerNativeTank tank=new DistillerNativeTank(this);
        final PolymerizerNativeOutput products=new PolymerizerNativeOutput(this);
        final IMjReceiver mj=new NeoDistillerMjReceiver(this);
        NeoPortEntity(net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState state){super(pos,state);}
    }
}
