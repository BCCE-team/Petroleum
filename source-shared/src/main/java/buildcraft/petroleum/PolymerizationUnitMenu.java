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

/** Two real port tanks and a persistent processing progress; all transferred state is server authoritative. */
final class PolymerizationUnitMenu extends AbstractContainerMenu {
    static final int COUNT=9, BUCKET=1000*DistillerStorage.UNIT;
    static final int WIDTH=176,HEIGHT=161,TANK_COUNT=2;
    static final int[] X={53,107},Y={25,25},W={16,16},H={38,38};
    static final int[] TANK_PARTS={5,9};
    static final int FLOW_X=70,FLOW_Y=38,FLOW_W=36,FLOW_H=9;
    private static Supplier<? extends MenuType<PolymerizationUnitMenu>> type;
    private final ContainerData data;
    private final Level level;
    private final BlockPos origin,clicked;
    private final Direction facing;

    static void bind(Supplier<? extends MenuType<PolymerizationUnitMenu>> supplier){type=supplier;}
    static MenuType<PolymerizationUnitMenu> type(){return Objects.requireNonNull(type).get();}
    static MenuType<PolymerizationUnitMenu> createType(){return PlatformMenus.create((id,inventory,buf)->new PolymerizationUnitMenu(id,inventory));}
    static SimpleMenuProvider provider(ServerPlayer player,BlockPos origin,Direction facing,BlockPos clicked){
        return new SimpleMenuProvider((id,inventory,p)->new PolymerizationUnitMenu(id,inventory,DistillerMenuPlatform.level(player),origin,facing,clicked),
                Component.translatable("container.buildcraftpetroleum.polymerization_unit"));
    }

    private PolymerizationUnitMenu(int id,Inventory inv){this(id,inv,null,null,null,null);}
    PolymerizationUnitMenu(int id,Inventory inv,Level level,BlockPos origin,Direction facing,BlockPos clicked){
        super(type(),id);this.level=level;this.origin=origin;this.facing=facing;this.clicked=clicked;
        data=level==null?new SimpleContainerData(COUNT):new ContainerData(){
            public int get(int i){
                if(i<8){var port=tank(i/4);if(port==null)return 0;int value=i%4<2?DistillerRegistry.id(port.fluid()):port.amount();
                    return (value >>> ((i%2)*16))&65535;}
                var controller=port(MachineLayout.POLYMERIZER.energyPart);
                return controller==null?0:Math.min(1000,controller.progress()*1000/DistillerProcessing.TICKS);
            }
            public void set(int i,int v){}
            public int getCount(){return COUNT;}
        };
        addDataSlots(data);
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,9+r*9+c,8+c*18,79+r*18,false));
        for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,c,8+c*18,137,true));
    }

    private AtmosphericDistillerPortEntity port(int part){return level==null?null:DistillerProcessing.port(level,origin,facing,MachineLayout.POLYMERIZER,part);}
    private AtmosphericDistillerPortEntity tank(int i){return port(TANK_PARTS[i]);}
    private int unpack(int i){return (data.get(i)&65535)|((data.get(i+1)&65535)<<16);}
    Fluid fluid(int i){return DistillerRegistry.byId(unpack(i*4));}
    int amount(int i){return unpack(i*4+2);}
    int progress(){return data.get(8);}

    @Override public boolean stillValid(Player player){
        if(level==null)return true;
        return player.isAlive()&&!player.isSpectator()&&DistillerMenuPlatform.level(player)==level
                &&player.distanceToSqr(clicked.getX()+.5,clicked.getY()+.5,clicked.getZ()+.5)<=64
                &&DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(MachineLayout.POLYMERIZER,origin,facing))
                &&port(MachineLayout.POLYMERIZER.energyPart)!=null&&tank(0)!=null&&tank(1)!=null;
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
        if(level==null || id<0||!stillValid(player))return false;
        if(id>=TANK_COUNT)return false;
        AtmosphericDistillerPortEntity tank=tank(id);ItemStack carried=getCarried();
        if(tank==null||carried.isEmpty()||carried.getCount()!=1)return false;
        if(carried.is(Items.BUCKET)){
            Fluid f=tank.fluid();if(tank.amount()<BUCKET||f==Fluids.EMPTY)return false;
            var bucket=DistillerRegistry.bucket(f);
            if(bucket==null||bucket==Items.AIR||bucket==Items.BUCKET)return false;
            if(tank.extract(f,BUCKET,true)!=BUCKET)return false;
            setCarried(new ItemStack(bucket));broadcastChanges();return true;
        }
        if(id!=0)return false; // only the feed port accepts an input
        Fluid f=DistillerProcessing.productFromBucket(carried.getItem());
        if(f==Fluids.EMPTY||tank.insert(f,BUCKET,false)!=BUCKET)return false;
        if(tank.insert(f,BUCKET,true)!=BUCKET)return false;
        setCarried(new ItemStack(Items.BUCKET));broadcastChanges();return true;
    }
    static int tankAt(double x,double y){
        for(int i=0;i<TANK_COUNT;i++)if(x>=X[i]&&x<X[i]+W[i]&&y>=Y[i]&&y<Y[i]+H[i])return i;
        return -1;
    }
}
