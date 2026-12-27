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

/** Three real port tanks and a persistent MJ buffer; all transferred state is server authoritative. */
final class CrackingUnitMenu extends AbstractContainerMenu {
    static final int COUNT=16, BUCKET=1000*DistillerStorage.UNIT;
    static final int WIDTH=176,HEIGHT=161,TANK_COUNT=3;
    static final int[] X={44,98,98},Y={25,56,12},W={16,34,34},H={38,17,17};
    static final int FLOW_X=61,FLOW_Y=11,FLOW_W=36,FLOW_H=63;
    static final int MODE_X=107,MODE_Y=34,MODE_SIZE=16,MODE_BUTTON_BASE=3;
    private static Supplier<? extends MenuType<CrackingUnitMenu>> type;
    private final ContainerData data;
    private final Level level;
    private final BlockPos origin,clicked;
    private final Direction facing;

    static void bind(Supplier<? extends MenuType<CrackingUnitMenu>> supplier){type=supplier;}
    static MenuType<CrackingUnitMenu> type(){return Objects.requireNonNull(type).get();}
    static MenuType<CrackingUnitMenu> createType(){return PlatformMenus.create((id,inventory,buf)->new CrackingUnitMenu(id,inventory));}
    static SimpleMenuProvider provider(ServerPlayer player,BlockPos origin,Direction facing,BlockPos clicked){
        return new SimpleMenuProvider((id,inventory,p)->new CrackingUnitMenu(id,inventory,DistillerMenuPlatform.level(player),origin,facing,clicked),
                Component.translatable("container.buildcraftpetroleum.cracking_unit"));
    }

    private CrackingUnitMenu(int id,Inventory inv){this(id,inv,null,null,null,null);}
    CrackingUnitMenu(int id,Inventory inv,Level level,BlockPos origin,Direction facing,BlockPos clicked){
        super(type(),id);this.level=level;this.origin=origin;this.facing=facing;this.clicked=clicked;
        data=level==null?new SimpleContainerData(COUNT):new ContainerData(){
            public int get(int i){
                if(i<12){var port=tank(i/4);if(port==null)return 0;int value=i%4<2?DistillerRegistry.id(port.fluid()):port.amount();
                    return (value >>> ((i%2)*16))&65535;}
                if(i<14){var port=port(MachineLayout.CRACKER.energyPart);long value=port==null?0:port.energy();return (int)((value>>>((i-12)*16))&65535);}
                var controller=port(MachineLayout.CRACKER.energyPart);
                if(i==15)return controller==null?CrackingMode.FUEL.id:controller.crackingMode().id;
                return controller==null?0:controller.progress()*1000/CrackingUnitProcessing.TICKS;
            }
            public void set(int i,int v){}
            public int getCount(){return COUNT;}
        };
        addDataSlots(data);
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,9+r*9+c,8+c*18,79+r*18,false));
        for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,c,8+c*18,137,true));
    }

    private AtmosphericDistillerPortEntity port(int part){return level==null?null:CrackingUnitProcessing.port(level,origin,facing,part);}
    private AtmosphericDistillerPortEntity tank(int i){return port(CrackingUnitProcessing.TANK_PARTS[i]);}
    private int unpack(int i){return (data.get(i)&65535)|((data.get(i+1)&65535)<<16);}
    Fluid fluid(int i){return DistillerRegistry.byId(unpack(i*4));}
    int amount(int i){return unpack(i*4+2);}
    long energy(){return Integer.toUnsignedLong(unpack(12));}
    int progress(){return data.get(14);}
    CrackingMode mode(){return CrackingMode.byId(data.get(15));}

    @Override public boolean stillValid(Player player){
        if(level==null)return true;
        return player.isAlive()&&!player.isSpectator()&&DistillerMenuPlatform.level(player)==level
                &&player.distanceToSqr(clicked.getX()+.5,clicked.getY()+.5,clicked.getZ()+.5)<=64
                &&DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(MachineLayout.CRACKER,origin,facing))
                &&port(MachineLayout.CRACKER.energyPart)!=null;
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
        if(id>=MODE_BUTTON_BASE){
            int modeId=id-MODE_BUTTON_BASE;
            if(!CrackingMode.validId(modeId)||!getCarried().isEmpty())return false;
            var controller=port(MachineLayout.CRACKER.energyPart);
            if(controller==null||!controller.selectCrackingMode(CrackingMode.byId(modeId)))return false;
            broadcastChanges();return true;
        }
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
    static boolean modeAt(double x,double y){
        return x>=MODE_X&&x<MODE_X+MODE_SIZE&&y>=MODE_Y&&y<MODE_Y+MODE_SIZE;
    }
    static int tankAt(double x,double y){
        for(int i=0;i<TANK_COUNT;i++)if(x>=X[i]&&x<X[i]+W[i]&&y>=Y[i]&&y<Y[i]+H[i])return i;
        return -1;
    }
}
