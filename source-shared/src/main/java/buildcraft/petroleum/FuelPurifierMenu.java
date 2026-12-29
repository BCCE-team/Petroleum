package buildcraft.petroleum;

import java.util.Objects;
import java.util.function.Supplier;
import buildcraft.lib.platform.registry.PlatformMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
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

/** Two persistent tanks, a persistent by-product slot, and server-authoritative transfers. */
final class FuelPurifierMenu extends AbstractContainerMenu {
    static final int WIDTH=176,HEIGHT=162,TANK_COUNT=2,COUNT=9;
    static final int BUCKET=1000*DistillerStorage.UNIT;
    // The supplied PNG includes one-pixel borders around each tank and slot.
    static final int[] X={53,107},Y={27,13},W={16,16},H={38,38};
    static final int[] TANK_PARTS={5,FuelPurifierProcessing.OUTPUT_PART};
    static final int FLOW_X=70,FLOW_Y=40,FLOW_W=36,FLOW_H=29;
    static final int OUTPUT_X=107,OUTPUT_Y=57,OUTPUT_SLOT=0;
    static final int INVENTORY_FIRST=1,HOTBAR_FIRST=28,SLOT_COUNT=37;
    private static Supplier<? extends MenuType<FuelPurifierMenu>> type;
    private final ContainerData data;
    private final Container items;
    private final Level level;
    private final BlockPos origin,clicked;
    private final Direction facing;

    static void bind(Supplier<? extends MenuType<FuelPurifierMenu>> supplier){type=supplier;}
    static MenuType<FuelPurifierMenu> type(){return Objects.requireNonNull(type).get();}
    static MenuType<FuelPurifierMenu> createType(){return PlatformMenus.create((id,inventory,buf)->new FuelPurifierMenu(id,inventory));}
    static SimpleMenuProvider provider(ServerPlayer player,BlockPos origin,Direction facing,BlockPos clicked){
        return new SimpleMenuProvider((id,inventory,p)->new FuelPurifierMenu(id,inventory,DistillerMenuPlatform.level(player),origin,facing,clicked),
                Component.translatable("container.buildcraftpetroleum.fuel_purifier"));
    }
    private FuelPurifierMenu(int id,Inventory inv){this(id,inv,null,null,null,null);}
    FuelPurifierMenu(int id,Inventory inv,Level level,BlockPos origin,Direction facing,BlockPos clicked){
        super(type(),id);this.level=level;this.origin=origin;this.facing=facing;this.clicked=clicked;
        if(level==null){
            data=new SimpleContainerData(COUNT);
            items=new SimpleContainer(1);
        }else{
            data=new ContainerData(){
                public int get(int i){
                    if(i<8){
                        var tank=tank(i/4);if(tank==null)return 0;
                        int value=i%4<2?DistillerRegistry.id(tank.fluid()):tank.amount();
                        return (value >>> ((i%2)*16))&65535;
                    }
                    var controller=port(MachineLayout.PURIFIER.energyPart);
                    return controller==null?0:Math.min(1000,controller.progress()*1000/FuelPurifierProcessing.TICKS);
                }
                public void set(int i,int v){}
                public int getCount(){return COUNT;}
            };
            items=new SulfurInventory();
        }
        addDataSlots(data);
        addSlot(DistillerMenuPlatform.outputSlot(items,OUTPUT_SLOT,OUTPUT_X,OUTPUT_Y));
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,9+r*9+c,8+c*18,80+r*18,false));
        for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,c,8+c*18,138,true));
    }

    private AtmosphericDistillerPortEntity port(int part){
        return level==null?null:DistillerProcessing.port(level,origin,facing,MachineLayout.PURIFIER,part);
    }
    private AtmosphericDistillerPortEntity tank(int i){return port(TANK_PARTS[i]);}
    private AtmosphericDistillerPortEntity sulfurPort(){return port(FuelPurifierProcessing.OUTPUT_PART);}
    private int unpack(int i){return (data.get(i)&65535)|((data.get(i+1)&65535)<<16);}
    Fluid fluid(int i){return DistillerRegistry.byId(unpack(i*4));}
    int amount(int i){return unpack(i*4+2);}
    int progress(){return data.get(8);}
    boolean sulfurEmpty(){return items.getItem(OUTPUT_SLOT).isEmpty();}

    @Override public boolean stillValid(Player player){
        if(level==null)return true;
        return player.isAlive()&&!player.isSpectator()&&DistillerMenuPlatform.level(player)==level
                &&player.distanceToSqr(clicked.getX()+.5,clicked.getY()+.5,clicked.getZ()+.5)<=64
                &&DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(MachineLayout.PURIFIER,origin,facing))
                &&port(MachineLayout.PURIFIER.energyPart)!=null&&tank(0)!=null&&tank(1)!=null&&sulfurPort()!=null;
    }

    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||!stillValid(player))return ItemStack.EMPTY;
        Slot slot=slots.get(index);
        if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),original=stack.copy();
        if(index==OUTPUT_SLOT){
            if(!moveItemStackTo(stack,INVENTORY_FIRST,SLOT_COUNT,true))return ItemStack.EMPTY;
        }else if(index<HOTBAR_FIRST){
            if(!moveItemStackTo(stack,HOTBAR_FIRST,SLOT_COUNT,false))return ItemStack.EMPTY;
        }else if(!moveItemStackTo(stack,INVENTORY_FIRST,HOTBAR_FIRST,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(stack.getCount()==original.getCount())return ItemStack.EMPTY;
        slot.onTake(player,stack);
        return original;
    }

    @Override public boolean clickMenuButton(Player player,int id){
        if(level==null||id<0||id>=TANK_COUNT||!stillValid(player))return false;
        AtmosphericDistillerPortEntity tank=tank(id);ItemStack carried=getCarried();
        if(tank==null||carried.isEmpty()||carried.getCount()!=1)return false;
        if(carried.is(Items.BUCKET)){
            Fluid f=tank.fluid();if(tank.amount()<BUCKET||f==Fluids.EMPTY)return false;
            var bucket=DistillerRegistry.bucket(f);
            if(bucket==null||bucket==Items.AIR||bucket==Items.BUCKET)return false;
            if(tank.extract(f,BUCKET,true)!=BUCKET)return false;
            setCarried(new ItemStack(bucket));broadcastChanges();return true;
        }
        if(id!=0)return false; // no player insertion into the product tank
        Fluid f=DistillerProcessing.productFromBucket(carried.getItem());
        if(f==Fluids.EMPTY||tank.insert(f,BUCKET,false)!=BUCKET)return false;
        if(tank.insert(f,BUCKET,true)!=BUCKET)return false;
        setCarried(new ItemStack(Items.BUCKET));broadcastChanges();return true;
    }

    static int tankAt(double x,double y){
        for(int i=0;i<TANK_COUNT;i++)if(x>=X[i]&&x<X[i]+W[i]&&y>=Y[i]&&y<Y[i]+H[i])return i;
        return -1;
    }

    /** Vanilla Slot expects a mutable live stack for split/merge operations. The
     * server wraps the output port's persistent product instead of owning any
     * sulfur in the menu itself. Closing the menu leaves the tank and slot intact. */
    private final class SulfurInventory implements Container {
        public int getContainerSize(){return 1;}
        public boolean isEmpty(){return getItem(OUTPUT_SLOT).isEmpty();}
        public ItemStack getItem(int index){
            var port=index==OUTPUT_SLOT?sulfurPort():null;
            return port==null?ItemStack.EMPTY:port.menuProductStack();
        }
        public ItemStack removeItem(int index,int amount){
            var port=index==OUTPUT_SLOT?sulfurPort():null;
            return port==null?ItemStack.EMPTY:port.extractProduct(amount,true);
        }
        public ItemStack removeItemNoUpdate(int index){
            var port=index==OUTPUT_SLOT?sulfurPort():null;if(port==null)return ItemStack.EMPTY;
            return port.extractProduct(port.menuProductStack().getCount(),true);
        }
        public void setItem(int index,ItemStack stack){
            var port=index==OUTPUT_SLOT?sulfurPort():null;if(port==null)return;
            ItemStack old=port.menuProductStack();
            if(!stack.isEmpty()){
                // Only an identical, reduced stack may replace the old one.
                if(old.isEmpty()||stack.getCount()>old.getCount())return;
                ItemStack expected=old.copy();expected.setCount(stack.getCount());
                if(!ItemStack.matches(stack,expected))return;
            }
            port.replaceProduct(stack,true);
        }
        public void setChanged(){var port=sulfurPort();if(port!=null)port.menuProductChanged();}
        public boolean stillValid(Player player){return FuelPurifierMenu.this.stillValid(player);}
        public boolean canPlaceItem(int index,ItemStack stack){return false;}
        public void clearContent(){var port=sulfurPort();if(port!=null)port.replaceProduct(ItemStack.EMPTY,true);}
    }
}
