package buildcraft.petroleum;

import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import buildcraft.lib.platform.registry.PlatformMenus;

/** No client-side machine state is trusted; vanilla menu properties synchronize the authoritative ports. */
final class DistillerMenu extends AbstractContainerMenu {
    static final int COUNT=27, BUCKET=1000*DistillerStorage.UNIT;
    static final int[] X={80,8,44,80,116,152}, Y={15,80,80,80,80,80};
    static final int TANK_WIDTH=16,TANK_HEIGHT=38;
    private static Supplier<? extends MenuType<DistillerMenu>> type;
    private final ContainerData data;
    private final Level level;
    private final BlockPos origin, clicked;
    private final Direction facing;
    static void bind(Supplier<? extends MenuType<DistillerMenu>> supplier){type=supplier;}
    static MenuType<DistillerMenu> type(){return Objects.requireNonNull(type).get();}
    static MenuType<DistillerMenu> createType(){return PlatformMenus.create((id,inventory,buf)->new DistillerMenu(id,inventory));}
    static SimpleMenuProvider provider(ServerPlayer player,BlockPos origin,Direction facing,BlockPos clicked){
        if(MachineLayout.of(DistillerMenuPlatform.level(player).getBlockState(clicked))==MachineLayout.VACUUM)
            return VacuumDistillerMenu.provider(player,origin,facing,clicked);
        if(MachineLayout.of(DistillerMenuPlatform.level(player).getBlockState(clicked))==MachineLayout.PURIFIER)
            return FuelPurifierMenu.provider(player,origin,facing,clicked);
        if(MachineLayout.of(DistillerMenuPlatform.level(player).getBlockState(clicked))==MachineLayout.PRESS)
            return PlasticPressMenu.provider(player,origin,facing,clicked);
        if(MachineLayout.of(DistillerMenuPlatform.level(player).getBlockState(clicked))==MachineLayout.POLYMERIZER)
            return PolymerizationUnitMenu.provider(player,origin,facing,clicked);
        if(MachineLayout.of(DistillerMenuPlatform.level(player).getBlockState(clicked))==MachineLayout.CRACKER)
            return CrackingUnitMenu.provider(player,origin,facing,clicked);
        return new SimpleMenuProvider((id,inventory,p)->new DistillerMenu(id,inventory,DistillerMenuPlatform.level(player),origin,facing,clicked),
            Component.translatable("container.buildcraftpetroleum.atmospheric_distiller"));
    }
    private DistillerMenu(int id,Inventory inventory){this(id,inventory,null,null,null,null);}
    DistillerMenu(int id,Inventory inv,Level level,BlockPos origin,Direction facing,BlockPos clicked){
        super(type(),id);this.level=level;this.origin=origin;this.facing=facing;this.clicked=clicked;
        this.data=level==null?new SimpleContainerData(COUNT):new ContainerData(){
            public int get(int i){
                if(i<24){var port=tank(i/4);if(port==null)return 0;int value=i%4<2?DistillerRegistry.id(port.fluid()):port.amount();
                    return (value >>> ((i%2)*16))&65535;}
                if(i<26){var port=port(AtmosphericDistillerBlock.ENERGY_PORT_PART);long value=port==null?0:port.energy();return (int)((value>>>((i-24)*16))&65535);}
                return progressPermille();
            }
            public void set(int i,int v){}
            public int getCount(){return COUNT;}
        };
        addDataSlots(data);
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,9+r*9+c,8+c*18,124+r*18,false));
        for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,c,8+c*18,182,true));
    }
    private AtmosphericDistillerPortEntity port(int part){
        return level==null?null:DistillerProcessing.port(level,origin,facing,part);
    }
    private AtmosphericDistillerPortEntity tank(int i){return port(DistillerStorage.TANK_PARTS[i]);}
    private int unpack(int i){return (data.get(i)&65535)|((data.get(i+1)&65535)<<16);}
    Fluid fluid(int i){return DistillerRegistry.byId(unpack(i*4));}
    int amount(int i){return unpack(i*4+2);}
    long energy(){return Integer.toUnsignedLong(unpack(24));}
    int progress(){return data.get(26);}
    private int progressPermille(){var controller=port(AtmosphericDistillerBlock.ENERGY_PORT_PART);return controller==null?0:controller.progress()*1000/DistillerProcessing.TICKS;}
    @Override public boolean stillValid(Player player){
        if(level==null)return true;
        return player.isAlive() && !player.isSpectator() && DistillerMenuPlatform.level(player)==level
            && player.distanceToSqr(clicked.getX()+.5,clicked.getY()+.5,clicked.getZ()+.5)<=64
            && DistillerConstruction.machinePattern(level,origin,facing) && port(AtmosphericDistillerBlock.ENERGY_PORT_PART)!=null;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),original=stack.copy();
        if(index<27){if(!moveItemStackTo(stack,27,36,false))return ItemStack.EMPTY;}
        else if(!moveItemStackTo(stack,0,27,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,stack);return original;
    }
    @Override public boolean clickMenuButton(Player player,int id){
        if(level==null || id<0 || id>=6 || !stillValid(player))return false;
        AtmosphericDistillerPortEntity tank=tank(id);ItemStack carried=getCarried();
        if(tank==null || carried.isEmpty() || carried.getCount()!=1)return false;
        if(carried.is(Items.BUCKET)){
            Fluid f=tank.fluid();
            if(tank.amount()<BUCKET || f==Fluids.EMPTY)return false;
            var bucket=DistillerRegistry.bucket(f);
            if(bucket==null || bucket==Items.AIR || bucket==Items.BUCKET)return false;
            if(tank.extract(f,BUCKET,true)!=BUCKET)return false;
            setCarried(new ItemStack(bucket));broadcastChanges();return true;
        }
        if(id!=0)return false;
        Fluid f=DistillerRegistry.oilFromBucket(carried.getItem());
        if(f==Fluids.EMPTY || tank.insert(f,BUCKET,false)!=BUCKET)return false;
        tank.insert(f,BUCKET,true);setCarried(new ItemStack(Items.BUCKET));broadcastChanges();return true;
    }
    static int tankAt(double x,double y){
        for(int i=0;i<6;i++)if(x>=X[i]&&x<X[i]+TANK_WIDTH&&y>=Y[i]&&y<Y[i]+TANK_HEIGHT)return i;
        return -1;
    }
}
