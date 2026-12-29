package buildcraft.petroleum;
import java.util.List;
import java.util.Optional;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.gui.GuiGraphics;
final class FuelPurifierScreen extends AbstractContainerScreen<FuelPurifierMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("buildcraftpetroleum","textures/gui/fuel_purifier.png");
    FuelPurifierScreen(FuelPurifierMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=FuelPurifierMenu.WIDTH;imageHeight=FuelPurifierMenu.HEIGHT;
    }
    private void drawPanel(GuiGraphics g,int mx,int my){
        g.blit(TEXTURE,leftPos,topPos,0,0,FuelPurifierMenu.WIDTH,FuelPurifierMenu.HEIGHT,256,256);
        for(int i=0;i<FuelPurifierMenu.TANK_COUNT;i++){
            int amount=menu.amount(i);if(amount<=0)continue;
            int width=FuelPurifierMenu.W[i],height=FuelPurifierMenu.H[i];
            int h=Math.max(1,Math.min(height,(int)((long)amount*height/DistillerStorage.CAPACITY)));
            int x=leftPos+FuelPurifierMenu.X[i],y=topPos+FuelPurifierMenu.Y[i];
            var fluid=menu.fluid(i);if(fluid==Fluids.EMPTY)continue;
            var fraction=PetroleumFraction.byFluidId(DistillerRegistry.name(fluid));
            boolean gas=fraction!=null&&fraction.isGas();
            if(gas){
                g.flush();
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                buildcraft.lib.client.render.fluid.FluidRenderer.drawFluidForGui(fluid,x,y+h,x+width,y,g.pose().last());
                RenderSystem.disableBlend();
            }else if(fraction!=null){
                // Match the atmospheric distiller and cracking unit: draw the actual still PNG,
                // not the BCCE atlas path, which can fail for add-on liquids.
                var texture=ResourceLocation.fromNamespaceAndPath("buildcraftpetroleum","textures/"+fraction.stillSprite()+".png");
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                for(int offset=0;offset<h;offset+=16){
                    int rows=Math.min(16,h-offset);
                    g.blit(texture,x,y+height-offset-rows,0,16-rows,width,rows,16,512);
                }
                g.flush();
                RenderSystem.disableBlend();
            }else{g.fill(x,y+height-h,x+width,y+height,0xff343434);}
        }
        // Overlay only the supplied transparent scale, not row 160 of the window border.
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        for(int i=0;i<FuelPurifierMenu.TANK_COUNT;i++)g.blit(TEXTURE,leftPos+FuelPurifierMenu.X[i],topPos+FuelPurifierMenu.Y[i],0,161,16,38,256,256);
        RenderSystem.disableBlend();
        // Supplied 36x29 branching progress arrow fills from left to right.
        int cols=Math.min(FuelPurifierMenu.FLOW_W,Math.max(0,menu.progress()*FuelPurifierMenu.FLOW_W/1000));
        if(cols>0){g.blit(TEXTURE,leftPos+FuelPurifierMenu.FLOW_X,topPos+FuelPurifierMenu.FLOW_Y,220,0,cols,FuelPurifierMenu.FLOW_H,256,256);}
    }
    private List<Component> tankTooltip(int i){
        var label=Component.translatable(i==0?"gui.buildcraftpetroleum.distiller.input":"gui.buildcraftpetroleum.fuel_purifier.output");
        var f=menu.fluid(i);
        var product=DistillerProcessing.productId(DistillerRegistry.name(f));
        var name=menu.amount(i)==0||f==Fluids.EMPTY?Component.translatable("gui.buildcraftpetroleum.distiller.empty")
                :product!=null?Component.translatable("fluid_type.buildcraftpetroleum."+product):new ItemStack(DistillerRegistry.bucket(f)).getHoverName();
        int n=menu.amount(i);
        String amount=n%DistillerStorage.UNIT==0?Integer.toString(n/DistillerStorage.UNIT):String.format(java.util.Locale.ROOT,"%.2f",n/(double)DistillerStorage.UNIT);
        return List.of(label,name,Component.translatable("gui.buildcraftpetroleum.distiller.amount",amount,DistillerStorage.CAPACITY_MB));
    }
    private void tankHover(GuiGraphics g,int mx,int my){
        int i=FuelPurifierMenu.tankAt(mx-leftPos,my-topPos);
        if(i>=0){g.renderTooltip(font,tankTooltip(i),Optional.empty(),mx,my);}
        else if(menu.sulfurEmpty()&&mx>=leftPos+FuelPurifierMenu.OUTPUT_X&&mx<leftPos+FuelPurifierMenu.OUTPUT_X+16&&my>=topPos+FuelPurifierMenu.OUTPUT_Y&&my<topPos+FuelPurifierMenu.OUTPUT_Y+16){g.renderTooltip(font,List.of(Component.translatable("item.buildcraftpetroleum.sulfur")),Optional.empty(),mx,my);}
        else if(mx>=leftPos+FuelPurifierMenu.FLOW_X&&mx<leftPos+FuelPurifierMenu.FLOW_X+FuelPurifierMenu.FLOW_W&&my>=topPos+FuelPurifierMenu.FLOW_Y&&my<topPos+FuelPurifierMenu.FLOW_Y+FuelPurifierMenu.FLOW_H){g.renderTooltip(font,List.of(Component.translatable("gui.buildcraftpetroleum.distiller.progress",menu.progress()/10)),Optional.empty(),mx,my);}
    }
    private boolean tankClick(double x,double y,int button){
        int i=FuelPurifierMenu.tankAt(x-leftPos,y-topPos);
        if(i>=0 && (button==0||button==1)){if(!menu.getCarried().isEmpty()&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);return true;}
        return false;
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){drawPanel(g,mx,my);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(imageWidth-font.width(title))/2,2,0x404040,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){super.render(g,mx,my,delta);renderTooltip(g,mx,my);tankHover(g,mx,my);}
    @Override public boolean mouseClicked(double x,double y,int button){return tankClick(x,y,button)||super.mouseClicked(x,y,button);}
}
