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
final class VacuumDistillerScreen extends AbstractContainerScreen<VacuumDistillerMenu> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/gui/vacuum_distiller.png");
    VacuumDistillerScreen(VacuumDistillerMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=VacuumDistillerMenu.WIDTH;imageHeight=VacuumDistillerMenu.HEIGHT;
    }
    private static Identifier fluidTexture(String id){
        String product=DistillerProcessing.productId(id);
        if(product!=null)return Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/blocks/fluids/"+product+"/still.png");
        // Residue is a separate BCCE sprite, not ordinary oil.
        String family=VacuumDistillerProcessing.RESIDUE_ID.equals(id)?"oil_residue":"oil";
        String phase=id.endsWith("_heat_2")?"searing":id.endsWith("_heat_1")?"hot":"cool";
        return Identifier.fromNamespaceAndPath("buildcraftenergy",DistillerFluidTextures.bcceStill(family,phase));
    }
    private void drawPanel(GuiGraphics g,int mx,int my){
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos,topPos,0,0,VacuumDistillerMenu.WIDTH,VacuumDistillerMenu.HEIGHT,256,256);
        for(int i=0;i<VacuumDistillerMenu.TANK_COUNT;i++){
            int amount=menu.amount(i);if(amount<=0)continue;
            int width=VacuumDistillerMenu.W[i],height=VacuumDistillerMenu.H[i];
            int h=Math.max(1,Math.min(height,(int)((long)amount*height/DistillerStorage.CAPACITY)));
            int x=leftPos+VacuumDistillerMenu.X[i],y=topPos+VacuumDistillerMenu.Y[i];
            var fluid=menu.fluid(i);if(fluid==Fluids.EMPTY)continue;var id=DistillerRegistry.name(fluid);var texture=fluidTexture(id);
            var fraction=PetroleumFraction.byFluidId(id);
            boolean gas=fraction!=null&&fraction.isGas();
            if(gas){
                // BCCE tanks use reversed Y bounds for lighter-than-air contents.
                // Use its registered still sprite (including animation and tint).
                buildcraft.lib.client.render.fluid.FluidRenderer.drawFluidForGui(fluid,x,gas?y+h:y+height-h,x+width,gas?y:y+height,g);
            }else if(VacuumDistillerProcessing.RESIDUE_ID.equals(id)||DistillerRegistry.isOil(fluid)||DistillerProcessing.productId(id)!=null){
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
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+44,topPos+25,0,162,16,38,256,256);
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+98,topPos+12,17,162,34,17,256,256);
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+98,topPos+56,17,162,34,17,256,256);
        // The illuminated split arrow is the 36x63 sprite at the upper right of the atlas.
        int cols=Math.min(VacuumDistillerMenu.FLOW_W,Math.max(0,menu.progress()*VacuumDistillerMenu.FLOW_W/1000));
        if(cols>0){g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+VacuumDistillerMenu.FLOW_X,topPos+VacuumDistillerMenu.FLOW_Y,220,0,cols,VacuumDistillerMenu.FLOW_H,256,256);}
    }
    private List<Component> tankTooltip(int i){
        var label=i==0?Component.translatable("gui.buildcraftpetroleum.distiller.input"):Component.translatable(i==1?"gui.buildcraftpetroleum.cracking_unit.primary":"gui.buildcraftpetroleum.cracking_unit.secondary");
        var f=menu.fluid(i);
        var product=DistillerProcessing.productId(DistillerRegistry.name(f));
        var name=menu.amount(i)==0||f==Fluids.EMPTY?Component.translatable("gui.buildcraftpetroleum.distiller.empty")
                :VacuumDistillerProcessing.RESIDUE_ID.equals(DistillerRegistry.name(f))?VacuumDistillerFluidNames.residue()
                :product!=null?Component.translatable("fluid_type.buildcraftpetroleum."+product):new ItemStack(DistillerRegistry.bucket(f)).getHoverName();
        int n=menu.amount(i);
        String amount=n%DistillerStorage.UNIT==0?Integer.toString(n/DistillerStorage.UNIT):String.format(java.util.Locale.ROOT,"%.2f",n/(double)DistillerStorage.UNIT);
        return List.of(label,name,Component.translatable("gui.buildcraftpetroleum.distiller.amount",amount,DistillerStorage.CAPACITY_MB));
    }
    private void tankHover(GuiGraphics g,int mx,int my){
        int i=VacuumDistillerMenu.tankAt(mx-leftPos,my-topPos);
        if(i>=0){g.setTooltipForNextFrame(font,tankTooltip(i),Optional.empty(),mx,my);}
        else if(mx>=leftPos+VacuumDistillerMenu.FLOW_X&&mx<leftPos+VacuumDistillerMenu.FLOW_X+VacuumDistillerMenu.FLOW_W&&my>=topPos+VacuumDistillerMenu.FLOW_Y&&my<topPos+VacuumDistillerMenu.FLOW_Y+VacuumDistillerMenu.FLOW_H){g.setTooltipForNextFrame(font,List.of(Component.translatable("gui.buildcraftpetroleum.distiller.progress",menu.progress()/10)),Optional.empty(),mx,my);}
    }
    private boolean tankClick(double x,double y,int button){
        int i=VacuumDistillerMenu.tankAt(x-leftPos,y-topPos);
        if(i>=0 && (button==0||button==1)){if(!menu.getCarried().isEmpty()&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);return true;}
        return false;
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){drawPanel(g,mx,my);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(imageWidth-font.width(title))/2,3,0x404040,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){super.render(g,mx,my,delta);renderTooltip(g,mx,my);tankHover(g,mx,my);}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubleClick){return tankClick(e.x(),e.y(),e.button())||super.mouseClicked(e,doubleClick);}
}
