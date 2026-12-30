package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/** One tank per fluid port; all quantities are in 1/81 mB to preserve Fabric transfers. */
abstract class DistillerStorage extends DistillerStoragePersistence {
    static final int CAPACITY_MB = 16000, UNIT = 81, CAPACITY = CAPACITY_MB * UNIT;
    static final long MJ_CAPACITY = 1000_000_000L;
    static final int[] TANK_PARTS = {8, 107, 88, 75, 56, 43};
    private Fluid fluid = Fluids.EMPTY;
    private ItemStack product=ItemStack.EMPTY;
    private int amount;
    private long energy;
    private int progress;
    private CrackingMode crackingMode=CrackingMode.FUEL;
    private String crackingBatch="";
    private int pressRecipe=-1;
    private ItemStack pressPreview=ItemStack.EMPTY;
    DistillerStorage(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type,pos,state); }
    final boolean input() { MachineLayout layout=MachineLayout.of(getBlockState()); return layout!=null && getBlockState().getValue(AtmosphericDistillerBlock.PART)==layout.inputPart; }
    final boolean canExtractExternally() { return !input() || MachineLayout.of(getBlockState())!=MachineLayout.DISTILLER; }
    final long energyCapacity() {
        MachineLayout layout=MachineLayout.of(getBlockState());
        return layout!=null && getBlockState().getValue(AtmosphericDistillerBlock.PART)==layout.energyPart?MJ_CAPACITY:0;
    }
    final boolean available() { return !isRemoved() && getLevel()!=null && !getLevel().isClientSide(); }
    final Fluid fluid() { return fluid; }
    final int amount() { return amount; }
    final long energy() { return energy; }
    final int progress() { return progress; }
    private boolean crackingController() {return MachineLayout.of(getBlockState())==MachineLayout.CRACKER && energyCapacity()>0;}
    private boolean purifierController(){return MachineLayout.of(getBlockState())==MachineLayout.PURIFIER&&energyCapacity()>0;}
    private boolean batchFeedController(){return crackingController()||purifierController();}
    final CrackingMode crackingMode(){return crackingMode;}
    final boolean selectCrackingMode(CrackingMode mode){
        if(!available()||!crackingController()||mode==null)return false;
        if(crackingMode!=mode){
            crackingMode=mode;
            // A mode change cancels uncommitted progress. No feed or MJ has been debited.
            progress=0;crackingBatch="";
            setChanged();
        }
        return true;
    }
    final void prepareCrackingBatch(String feed){
        if(!crackingBatch.equals(feed)){
            progress=0;crackingBatch=feed;setChanged();
        }
    }
    @Override final String savedCrackingBatch(){return batchFeedController()?crackingBatch:"";}
    @Override final void restoreCrackingBatch(String feed){
        PetroleumFraction fraction=PetroleumFraction.byId(feed);
        boolean valid=crackingController()?fraction!=null:purifierController()&&FuelPurifierProcessing.recipe(fraction)!=null;
        crackingBatch=valid?feed:"";
        if(batchFeedController()&&crackingBatch.isEmpty())progress=0;
    }
    @Override final int savedCrackingMode(){return crackingController()?crackingMode.id:CrackingMode.FUEL.id;}
    @Override final void restoreCrackingMode(int id){crackingMode=crackingController()?CrackingMode.byId(id):CrackingMode.FUEL;}

    final boolean pressController(){return MachineLayout.of(getBlockState())==MachineLayout.PRESS&&energyCapacity()>0;}
    final int pressRecipe(){return pressController()?pressRecipe:-1;}
    final boolean selectPressRecipe(int recipe){
        if(!available()||!pressController()||recipe!=-1&&!PlasticPressRecipes.valid(recipe))return false;
        if(pressRecipe!=recipe){pressRecipe=recipe;resetPressBatch();setChanged();}
        return true;
    }
    final void preparePressBatch(ItemStack result){
        if(pressPreview.isEmpty()||!BundleStorage.sameItem(pressPreview,result)||pressPreview.getCount()!=result.getCount()){
            progress=0;pressPreview=result.copy();setChanged();
        }
    }
    final void advancePressProgress(){progress++;setChanged();if(progress==1||(progress&1)==0)syncPress();}
    final void resetPressBatch(){
        if(progress!=0||!pressPreview.isEmpty()){progress=0;pressPreview=ItemStack.EMPTY;setChanged();syncPress();}
    }
    final void finishPressBatch(long cost){finishBatch(cost);pressPreview=ItemStack.EMPTY;}
    final int pressRenderProgress(){return pressController()&&!pressPreview.isEmpty()?progress:0;}
    final ItemStack pressRenderStack(){return pressController()?pressPreview.copy():ItemStack.EMPTY;}
    final void syncPress(){
        if(available()&&pressController())
            PlasticPressSync.send(this);
    }
    @Override final int savedPressRecipe(){return pressRecipe();}
    @Override final ItemStack savedPressPreview(){return pressRenderStack();}
    @Override final void restorePressRecipe(int id,ItemStack preview){
        pressRecipe=pressController()&&PlasticPressRecipes.valid(id)?id:-1;
        pressPreview=pressRecipe>=0&&progress>0?preview.copy():ItemStack.EMPTY;
        if(pressController()&&pressPreview.isEmpty())progress=0;
    }

    final void advanceProgress() { progress++; setChanged(); }
    // Called only after all batch participants have passed preflight, before change notifications.
    final void finishBatch() { finishBatch(DistillerProcessing.COST); }
    final void finishBatch(long cost) { energy -= cost; progress = 0; crackingBatch=""; }
    final void resetProgress() { if(progress!=0||!crackingBatch.isEmpty()){progress=0;crackingBatch="";setChanged();} }
    final boolean accepts(Fluid candidate) {
        if(!input() || candidate==Fluids.EMPTY) return false;
        if(MachineLayout.of(getBlockState())==MachineLayout.DISTILLER) return DistillerRegistry.isOil(candidate);
        if(MachineLayout.of(getBlockState())==MachineLayout.POLYMERIZER)
            return PetroleumFraction.byFluidId(DistillerRegistry.name(candidate))==PetroleumFraction.POLYMER_FEEDSTOCK;
        if(MachineLayout.of(getBlockState())==MachineLayout.PRESS)
            return PetroleumFraction.byFluidId(DistillerRegistry.name(candidate))==PetroleumFraction.LIQUID_PLASTIC;
        if(MachineLayout.of(getBlockState())==MachineLayout.PURIFIER)
            return FuelPurifierProcessing.acceptsFeed(candidate);
        if(MachineLayout.of(getBlockState())==MachineLayout.VACUUM)
            return PetroleumFraction.byFluidId(DistillerRegistry.name(candidate))==PetroleumFraction.MAZUT;
        return CrackingUnitProcessing.acceptsFeed(candidate);
    }
    // Purifier sulfur shares the fluid output's persistent inventory; there is no separate item flange.
    private boolean purifierProductPort(){return MachineLayout.of(getBlockState())==MachineLayout.PURIFIER
            && getBlockState().getValue(AtmosphericDistillerBlock.PART)==FuelPurifierProcessing.OUTPUT_PART;}
    final boolean productPort(){MachineLayout kind=MachineLayout.of(getBlockState()); return kind!=null
            && (kind.itemSide(getBlockState().getValue(AtmosphericDistillerBlock.PART))!=null||purifierProductPort());}
    final boolean itemInputPort(){
        MachineLayout kind=MachineLayout.of(getBlockState());
        return kind==MachineLayout.PRESS&&kind.itemInputSide(getBlockState().getValue(AtmosphericDistillerBlock.PART))!=null;
    }
    final boolean itemPortAccepts(ItemStack stack){
        if(!itemInputPort()||stack.isEmpty())return false;
        return getBlockState().getValue(AtmosphericDistillerBlock.PART)==PlasticPressProcessing.DYE_PART
                ?PlasticPressRecipes.isDye(stack):PlasticPressRecipes.isAdditive(stack);
    }
    final ItemStack productStack(){return product.copy();}
    // Vanilla menu slots require the live stack for split/merge operations.
    final ItemStack menuProductStack(){return product;}
    final void menuProductChanged(){
        if(product.isEmpty())product=ItemStack.EMPTY;
        else if(itemInputPort()&&!itemPortAccepts(product))throw new IllegalStateException("Invalid press ingredient slot");
        setChanged();
    }
    /** Native adapters share the same transactional insertion/preflight. */
    final ItemStack insertProduct(ItemStack offered,boolean execute){
        if(!available()||!itemPortAccepts(offered)||!product.isEmpty()&&!BundleStorage.sameItem(product,offered))return offered.copy();
        int n=Math.min(offered.getCount(),offered.getMaxStackSize()-product.getCount());
        if(n<=0)return offered.copy();
        if(execute){ItemStack next=product.isEmpty()?offered.copy():product.copy();next.setCount(product.getCount()+n);replaceProduct(next,true);}
        ItemStack rest=offered.copy();rest.shrink(n);return rest;
    }
    final void replaceProduct(ItemStack stack,boolean dirty){
        product=(productPort()||itemPortAccepts(stack))&&(!purifierProductPort()||stack.isEmpty()||stack.is(FuelPurifierContent.sulfur()))
                ?stack.copy():ItemStack.EMPTY;
        if(!product.isEmpty()&&product.getCount()>product.getMaxStackSize())product.setCount(product.getMaxStackSize());
        if(dirty)setChanged();
    }
    final ItemStack extractProduct(int requested,boolean execute){
        if(!available()||!productPort()||requested<=0||product.isEmpty())return ItemStack.EMPTY;
        ItemStack extracted=product.copy(); extracted.setCount(Math.min(requested,product.getCount()));
        if(execute){ItemStack rest=product.copy();rest.shrink(extracted.getCount());replaceProduct(rest,true);}
        return extracted;
    }
    @Override final ItemStack savedProduct(){return productStack();}
    @Override final void restoreProduct(ItemStack stack){replaceProduct(stack,false);}
    final int insert(Fluid candidate, int offered, boolean execute) {
        if (!available() || !accepts(candidate) || offered <= 0 || (amount > 0 && fluid != candidate)) return 0;
        int n=Math.min(offered,CAPACITY-amount);
        if(execute && n>0) replaceContents(candidate,amount+n,true);
        return n;
    }
    final int extract(Fluid candidate, int requested, boolean execute) {
        if (!available() || fluid!=candidate || requested<=0) return 0;
        int n=Math.min(amount,requested);
        if(execute && n>0) replaceContents(fluid,amount-n,true);
        return n;
    }
    /** Internal production preflight. Output pipes may extract but may never insert. */
    final int produce(Fluid candidate,int offered,boolean execute) {
        if(!available() || input() || energyCapacity()!=0 || itemInputPort() || MachineLayout.of(getBlockState())==MachineLayout.PRESS || candidate==Fluids.EMPTY || offered<=0 || (amount>0 && candidate!=fluid)) return 0;
        int n=Math.min(offered,CAPACITY-amount);
        if(execute && n>0) replaceContents(candidate,amount+n,true);
        return n;
    }
    final void replaceContents(Fluid f,int n,boolean dirty) {
        amount=Math.max(0,Math.min(CAPACITY,n));
        fluid=amount==0?Fluids.EMPTY:f;
        if(dirty) setChanged();
    }
    final long receive(long offered,boolean execute) {
        if(!available() || energyCapacity()==0 || offered<=0) return 0;
        long n=Math.min(offered,energyCapacity()-energy);
        if(execute && n>0){energy+=n;setChanged();}
        return n;
    }
    @Override final String savedFluid(){return DistillerRegistry.name(fluid);}
    @Override final int savedAmount(){return amount;}
    @Override final long savedEnergy(){return energy;}
    @Override final int savedProgress(){return progress;}
    @Override final void restoreProgress(int ticks){progress=Math.max(0,Math.min((pressController()?PlasticPressProcessing.TICKS:DistillerProcessing.TICKS)-1,ticks));}
    @Override final void restore(String id,int n,long mj){
        Fluid f=DistillerRegistry.fluid(id);
        replaceContents(f,f==Fluids.EMPTY?0:n,false);
        energy=Math.max(0,Math.min(energyCapacity(),mj));
    }
}
