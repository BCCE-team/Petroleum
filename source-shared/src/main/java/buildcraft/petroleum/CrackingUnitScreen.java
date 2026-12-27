package buildcraft.petroleum;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
final class CrackingUnitScreen extends AbstractContainerScreen<CrackingUnitMenu> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/gui/cracking.png");
    CrackingUnitScreen(CrackingUnitMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=CrackingUnitMenu.WIDTH;imageHeight=CrackingUnitMenu.HEIGHT;
    }
    private static Identifier fluidTexture(String id){
        String product=DistillerProcessing.productId(id);
        if(product!=null)return Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/blocks/fluids/"+product+"/still.png");
        String phase=id.endsWith("_heat_2")?"searing":id.endsWith("_heat_1")?"hot":"cool";
        return Identifier.fromNamespaceAndPath("buildcraftenergy","textures/blocks/fluids/oil/"+phase+"_still.png");
    }
    private void drawPanel(GuiGraphics g,int mx,int my){
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos,topPos,0,0,CrackingUnitMenu.WIDTH,CrackingUnitMenu.HEIGHT,256,256);
        boolean hovered=CrackingUnitMenu.modeAt(mx-leftPos,my-topPos);
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+CrackingUnitMenu.MODE_X,topPos+CrackingUnitMenu.MODE_Y,menu.mode().textureX,hovered?240:224,CrackingUnitMenu.MODE_SIZE,CrackingUnitMenu.MODE_SIZE,256,256);
        for(int i=0;i<CrackingUnitMenu.TANK_COUNT;i++){
            int amount=menu.amount(i);if(amount<=0)continue;
            int width=CrackingUnitMenu.W[i],height=CrackingUnitMenu.H[i];
            int h=Math.max(1,Math.min(height,(int)((long)amount*height/DistillerStorage.CAPACITY)));
            int x=leftPos+CrackingUnitMenu.X[i],y=topPos+CrackingUnitMenu.Y[i];
            var fluid=menu.fluid(i);var id=DistillerRegistry.name(fluid);var texture=fluidTexture(id);
            var fraction=PetroleumFraction.byFluidId(id);
            boolean gas=fraction!=null&&fraction.isGas();
            if(gas){
                // BCCE tanks use reversed Y bounds for lighter-than-air contents.
                // Use its registered still sprite (including animation and tint).
                buildcraft.lib.client.render.fluid.FluidRenderer.drawFluidForGui(fluid,x,y+h,x+width,y,g);
            }else if(DistillerRegistry.isOil(fluid)||DistillerProcessing.productId(id)!=null){
                // Tile the first 16x16 still frame across wide tanks without stretching it.
                for(int dx=0;dx<width;dx+=16){
                    int cols=Math.min(16,width-dx);
                    for(int offset=0;offset<h;offset+=16){
                        int rows=Math.min(16,h-offset);
                        g.blit(RenderPipelines.GUI_TEXTURED,texture,x+dx,y+height-offset-rows,0,16-rows,cols,rows,16,512);
                    }
                }
            }else{g.fill(x,y+height-h,x+width,y+height,0xff343434);}
        }
        // Draw only the interior scale marks; never overlay the GUI/tank border.
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+44,topPos+25,0,161,16,38,256,256);
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+98,topPos+12,17,161,34,17,256,256);
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+98,topPos+56,17,161,34,17,256,256);
        // The illuminated split arrow is the 36x63 sprite at the upper right of the atlas.
        int cols=Math.min(CrackingUnitMenu.FLOW_W,Math.max(0,menu.progress()*CrackingUnitMenu.FLOW_W/1000));
        if(cols>0){g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+CrackingUnitMenu.FLOW_X,topPos+CrackingUnitMenu.FLOW_Y,220,0,cols,CrackingUnitMenu.FLOW_H,256,256);}
    }
    private List<Component> tankTooltip(int i){
        var label=i==0?Component.translatable("gui.buildcraftpetroleum.distiller.input"):Component.translatable(i==1?"gui.buildcraftpetroleum.cracking_unit.primary":"gui.buildcraftpetroleum.cracking_unit.secondary");
        var f=menu.fluid(i);
        var product=DistillerProcessing.productId(DistillerRegistry.name(f));
        var name=menu.amount(i)==0||f==Fluids.EMPTY?Component.translatable("gui.buildcraftpetroleum.distiller.empty")
                :product!=null?Component.translatable("fluid_type.buildcraftpetroleum."+product):new ItemStack(DistillerRegistry.bucket(f)).getHoverName();
        int n=menu.amount(i);
        String amount=n%DistillerStorage.UNIT==0?Integer.toString(n/DistillerStorage.UNIT):String.format(java.util.Locale.ROOT,"%.2f",n/(double)DistillerStorage.UNIT);
        return List.of(label,name,Component.translatable("gui.buildcraftpetroleum.distiller.amount",amount,DistillerStorage.CAPACITY_MB));
    }
    private void tankHover(GuiGraphics g,int mx,int my){
        int i=CrackingUnitMenu.tankAt(mx-leftPos,my-topPos);
        if(CrackingUnitMenu.modeAt(mx-leftPos,my-topPos)){g.setTooltipForNextFrame(font,List.of(Component.translatable(menu.mode().translationKey),Component.translatable("gui.buildcraftpetroleum.cracking_unit.mode.switch")),Optional.empty(),mx,my);}
        else if(i>=0){g.setTooltipForNextFrame(font,tankTooltip(i),Optional.empty(),mx,my);}
        else if(mx>=leftPos+CrackingUnitMenu.FLOW_X&&mx<leftPos+CrackingUnitMenu.FLOW_X+CrackingUnitMenu.FLOW_W&&my>=topPos+CrackingUnitMenu.FLOW_Y&&my<topPos+CrackingUnitMenu.FLOW_Y+CrackingUnitMenu.FLOW_H){g.setTooltipForNextFrame(font,List.of(Component.translatable("gui.buildcraftpetroleum.distiller.progress",menu.progress()/10)),Optional.empty(),mx,my);}
    }
    private boolean tankClick(double x,double y,int button){
        if(CrackingUnitMenu.modeAt(x-leftPos,y-topPos)){
            if(button==0&&menu.getCarried().isEmpty()&&minecraft.gameMode!=null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId,CrackingUnitMenu.MODE_BUTTON_BASE+menu.mode().other().id);
            return true;
        }
        int i=CrackingUnitMenu.tankAt(x-leftPos,y-topPos);
        if(i>=0 && (button==0||button==1)){if(!menu.getCarried().isEmpty()&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);return true;}
        return false;
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){drawPanel(g,mx,my);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(imageWidth-font.width(title))/2,3,0x404040,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){super.render(g,mx,my,delta);renderTooltip(g,mx,my);tankHover(g,mx,my);}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubleClick){return tankClick(e.x(),e.y(),e.button())||super.mouseClicked(e,doubleClick);}
}
