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

/** Real persistent port slots plus virtual recipe buttons. Only the server can select or produce a batch. */
final class PlasticPressMenu extends AbstractContainerMenu {
    static final int WIDTH=176,HEIGHT=214;
    static final int TANK_X=8,TANK_Y=52,TANK_W=16,TANK_H=38;
    static final int DYE_X=8,DYE_Y=22,ADDITIVE_X=8,ADDITIVE_Y=104,OUTPUT_X=153,OUTPUT_Y=60;
    static final int FLOW_X=132,FLOW_Y=63,FLOW_W=18,FLOW_H=9;
    static final int DYE_SLOT=0, ADDITIVE_SLOT=1, OUTPUT_SLOT=2;
    static final int DYE_PART=1, ADDITIVE_PART=3, OUTPUT_PART=9;
    static final int INVENTORY_FIRST=3, HOTBAR_FIRST=30, SLOT_COUNT=39;
    static final int TANK_BUTTON=0, CLEAR_BUTTON=1, RECIPE_BUTTON_FIRST=2;
    static final int COUNT=6, BUCKET=1000*DistillerStorage.UNIT;
    private static Supplier<? extends MenuType<PlasticPressMenu>> type;
    private final ContainerData data;
    private final Container items;
    private final Level level;
    private final BlockPos origin,clicked;
    private final Direction facing;

    static void bind(Supplier<? extends MenuType<PlasticPressMenu>> supplier){type=supplier;}
    static MenuType<PlasticPressMenu> type(){return Objects.requireNonNull(type).get();}
    static MenuType<PlasticPressMenu> createType(){return PlatformMenus.create((id,inventory,buf)->new PlasticPressMenu(id,inventory));}
    static SimpleMenuProvider provider(ServerPlayer player,BlockPos origin,Direction facing,BlockPos clicked){
        return new SimpleMenuProvider((id,inventory,p)->new PlasticPressMenu(id,inventory,DistillerMenuPlatform.level(player),origin,facing,clicked),
                Component.translatable("container.buildcraftpetroleum.plastic_press"));
    }
    private PlasticPressMenu(int id,Inventory inv){this(id,inv,null,null,null,null);}
    PlasticPressMenu(int id,Inventory inv,Level level,BlockPos origin,Direction facing,BlockPos clicked){
        super(type(),id);this.level=level;this.origin=origin;this.facing=facing;this.clicked=clicked;
        if(level==null){
            data=new SimpleContainerData(COUNT);
            data.set(5,-1);
            items=new SimpleContainer(3);
        }else{
            data=new ContainerData(){
                public int get(int i){
                    if(i<4){var tank=tank();if(tank==null)return 0;int value=i<2?DistillerRegistry.id(tank.fluid()):tank.amount();
                        return (value >>> ((i%2)*16))&65535;}
                    var controller=controller();
                    if(i==5)return controller==null?-1:controller.pressRecipe();
                    return controller==null?0:Math.min(1000,controller.progress()*1000/PlasticPressProcessing.TICKS);
                }
                public void set(int i,int v){}
                public int getCount(){return COUNT;}
            };
            items=new PortInventory();
        }
        addDataSlots(data);
        addSlot(DistillerMenuPlatform.pressSlot(items,DYE_SLOT,DYE_X,DYE_Y,PlasticPressRecipes::isDye));
        addSlot(DistillerMenuPlatform.pressSlot(items,ADDITIVE_SLOT,ADDITIVE_X,ADDITIVE_Y,PlasticPressRecipes::isAdditive));
        addSlot(DistillerMenuPlatform.pressSlot(items,OUTPUT_SLOT,OUTPUT_X,OUTPUT_Y,stack->false));
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,9+r*9+c,8+c*18,132+r*18,false));
        for(int c=0;c<9;c++)addSlot(DistillerMenuPlatform.slot(inv,c,8+c*18,190,true));
    }

    private AtmosphericDistillerPortEntity port(int part){return level==null?null:DistillerProcessing.port(level,origin,facing,MachineLayout.PRESS,part);}
    private AtmosphericDistillerPortEntity tank(){return port(MachineLayout.PRESS.inputPart);}
    private AtmosphericDistillerPortEntity controller(){return port(MachineLayout.PRESS.energyPart);}
    private AtmosphericDistillerPortEntity itemPort(int index){
        return switch(index){case DYE_SLOT->port(DYE_PART);case ADDITIVE_SLOT->port(ADDITIVE_PART);case OUTPUT_SLOT->port(OUTPUT_PART);default->null;};
    }
    private int unpack(int i){return (data.get(i)&65535)|((data.get(i+1)&65535)<<16);}
    Fluid fluid(){return DistillerRegistry.byId(unpack(0));}
    int amount(){return unpack(2);}
    int progress(){return data.get(4);}
    int selectedRecipe(){return data.get(5);}
    int recipeCount(){return PlasticPressRecipes.count();}
    ItemStack recipeStack(int recipe){return PlasticPressRecipes.stack(recipe,items.getItem(DYE_SLOT));}
    boolean needsAdditive(int recipe){return !PlasticPressRecipes.hasAdditive(recipe,items.getItem(ADDITIVE_SLOT));}
    static boolean tankAt(double x,double y){return x>=TANK_X&&x<TANK_X+TANK_W&&y>=TANK_Y&&y<TANK_Y+TANK_H;}

    @Override public boolean stillValid(Player player){
        if(level==null)return true;
        return player.isAlive()&&!player.isSpectator()&&DistillerMenuPlatform.level(player)==level
                &&player.distanceToSqr(clicked.getX()+.5,clicked.getY()+.5,clicked.getZ()+.5)<=64
                &&DistillerConstruction.machinePattern(level,new DistillerConstruction.Selection(MachineLayout.PRESS,origin,facing))
                &&controller()!=null&&tank()!=null&&itemPort(DYE_SLOT)!=null&&itemPort(ADDITIVE_SLOT)!=null&&itemPort(OUTPUT_SLOT)!=null;
    }

    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size()||!stillValid(player))return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;
        ItemStack stack=slot.getItem(),original=stack.copy();
        if(index<INVENTORY_FIRST){
            if(!moveItemStackTo(stack,INVENTORY_FIRST,SLOT_COUNT,true))return ItemStack.EMPTY;
        }else{
            boolean moved=false;
            if(PlasticPressRecipes.isDye(stack))moved=moveItemStackTo(stack,DYE_SLOT,DYE_SLOT+1,false);
            else if(PlasticPressRecipes.isAdditive(stack))moved=moveItemStackTo(stack,ADDITIVE_SLOT,ADDITIVE_SLOT+1,false);
            // Never route an item from the player inventory into the output storage.
            if(!moved){
                if(index<HOTBAR_FIRST){if(!moveItemStackTo(stack,HOTBAR_FIRST,SLOT_COUNT,false))return ItemStack.EMPTY;}
                else if(!moveItemStackTo(stack,INVENTORY_FIRST,HOTBAR_FIRST,false))return ItemStack.EMPTY;
            }
        }
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        if(stack.getCount()==original.getCount())return ItemStack.EMPTY;
        slot.onTake(player,stack);
        return original;
    }

    @Override public boolean clickMenuButton(Player player,int id){
        if(level==null||!stillValid(player)||id<0)return false;
        if(id==TANK_BUTTON)return transferBucket();
        var controller=controller();if(controller==null)return false;
        if(id==CLEAR_BUTTON){
            boolean accepted=controller.selectPressRecipe(-1);
            if(accepted)broadcastChanges();return accepted;
        }
        int recipe=id-RECIPE_BUTTON_FIRST;
        if(recipe<0||recipe>=recipeCount()||recipeStack(recipe).isEmpty())return false;
        boolean accepted=controller.selectPressRecipe(recipe);
        if(accepted)broadcastChanges();return accepted;
    }
    private boolean transferBucket(){
        var tank=tank();ItemStack carried=getCarried();
        if(tank==null||carried.isEmpty()||carried.getCount()!=1)return false;
        if(carried.is(Items.BUCKET)){
            Fluid f=tank.fluid();if(tank.amount()<BUCKET||f==Fluids.EMPTY)return false;
            var bucket=DistillerRegistry.bucket(f);
            if(bucket==null||bucket==Items.AIR||bucket==Items.BUCKET||tank.extract(f,BUCKET,true)!=BUCKET)return false;
            setCarried(new ItemStack(bucket));broadcastChanges();return true;
        }
        Fluid f=DistillerProcessing.productFromBucket(carried.getItem());
        if(f==Fluids.EMPTY||tank.insert(f,BUCKET,false)!=BUCKET||tank.insert(f,BUCKET,true)!=BUCKET)return false;
        setCarried(new ItemStack(Items.BUCKET));broadcastChanges();return true;
    }

    /** Vanilla Slot and quick-move require a live stack reference for in-place grow/shrink.
     * The server wraps the actual per-port store; the client uses a normal synced SimpleContainer.
     * This menu does not own its contents and therefore never clears/drops them when closed. */
    private final class PortInventory implements Container {
        public int getContainerSize(){return 3;}
        public boolean isEmpty(){return getItem(0).isEmpty()&&getItem(1).isEmpty()&&getItem(2).isEmpty();}
        public ItemStack getItem(int index){var port=itemPort(index);return port==null?ItemStack.EMPTY:port.menuProductStack();}
        public ItemStack removeItem(int index,int amount){
            var port=itemPort(index);if(port==null||amount<=0)return ItemStack.EMPTY;
            ItemStack stack=port.menuProductStack();
            if(stack.isEmpty())return ItemStack.EMPTY;
            ItemStack taken=stack.split(amount);
            port.menuProductChanged();return taken;
        }
        public ItemStack removeItemNoUpdate(int index){
            var port=itemPort(index);if(port==null)return ItemStack.EMPTY;
            ItemStack taken=port.productStack();
            port.replaceProduct(ItemStack.EMPTY,true);return taken;
        }
        public void setItem(int index,ItemStack stack){
            var port=itemPort(index);if(port==null)return;
            if(index==OUTPUT_SLOT){
                ItemStack old=port.menuProductStack();
                // Only removal/reduction is accepted; no GUI action is allowed to insert into output.
                if(!stack.isEmpty()){
                    if(old.isEmpty()||stack.getCount()>old.getCount())return;
                    ItemStack expected=old.copy();expected.setCount(stack.getCount());
                    if(!ItemStack.matches(stack,expected))return;
                }
            }else if(!stack.isEmpty()&&!port.itemPortAccepts(stack))return;
            port.replaceProduct(stack,true);
        }
        public void setChanged(){for(int i=0;i<3;i++){var port=itemPort(i);if(port!=null)port.menuProductChanged();}}
        public boolean stillValid(Player player){return PlasticPressMenu.this.stillValid(player);}
        public boolean canPlaceItem(int index,ItemStack stack){return index==DYE_SLOT?PlasticPressRecipes.isDye(stack):index==ADDITIVE_SLOT&&PlasticPressRecipes.isAdditive(stack);}
        public void clearContent(){for(int i=0;i<3;i++){var port=itemPort(i);if(port!=null)port.replaceProduct(ItemStack.EMPTY,true);}}
    }
}
