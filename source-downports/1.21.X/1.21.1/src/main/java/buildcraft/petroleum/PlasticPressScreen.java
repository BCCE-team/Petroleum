package buildcraft.petroleum;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.client.gui.GuiGraphics;
final class PlasticPressScreen extends AbstractContainerScreen<PlasticPressMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("buildcraftpetroleum","textures/gui/plastic_press.png");
    private double scrollRow;
    private boolean draggingScrollbar;
    PlasticPressScreen(PlasticPressMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=PlasticPressMenu.WIDTH;imageHeight=PlasticPressMenu.HEIGHT;
    }
    private void sprite(GuiGraphics g,ResourceLocation texture,int x,int y,int u,int v,int w,int h,int texW,int texH){
        g.blit(texture,x,y,u,v,w,h,texW,texH);
    }
    private void color(GuiGraphics g,int x,int y,int w,int h,int argb){g.fill(x,y,x+w,y+h,argb);}
    private void item(GuiGraphics g,ItemStack stack,int x,int y){
        g.renderItem(stack,x,y);
        g.renderItemDecorations(font,stack,x,y);
    }
    private void tooltip(GuiGraphics g,List<Component> lines,int mx,int my){
        g.renderTooltip(font,lines,Optional.empty(),mx,my);
    }
    private int row(){return PlasticPressGuiLayout.clampRow((int)Math.round(scrollRow),menu.recipeCount());}
    private void drawPanel(GuiGraphics g,int mx,int my){
        sprite(g,TEXTURE,leftPos,topPos,0,0,PlasticPressMenu.WIDTH,PlasticPressMenu.HEIGHT,256,256);
        int amount=menu.amount();
        if(amount>0&&menu.fluid()!=Fluids.EMPTY){
            int h=Math.max(1,Math.min(PlasticPressMenu.TANK_H,(int)((long)amount*PlasticPressMenu.TANK_H/DistillerStorage.CAPACITY)));
            var fraction=PetroleumFraction.byFluidId(DistillerRegistry.name(menu.fluid()));
            int x=leftPos+PlasticPressMenu.TANK_X,y=topPos+PlasticPressMenu.TANK_Y;
            if(fraction!=null){
                var liquid=ResourceLocation.fromNamespaceAndPath("buildcraftpetroleum","textures/"+fraction.stillSprite()+".png");
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                for(int offset=0;offset<h;offset+=16){
                    int rows=Math.min(16,h-offset);
                    sprite(g,liquid,x,y+PlasticPressMenu.TANK_H-offset-rows,0,16-rows,PlasticPressMenu.TANK_W,rows,16,512);
                }
                g.flush();
                RenderSystem.disableBlend();
            }else color(g,x,y+PlasticPressMenu.TANK_H-h,PlasticPressMenu.TANK_W,h,0xff343434);
        }
        // The user-supplied calibration marks occupy only this transparent region.
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        sprite(g,TEXTURE,leftPos+PlasticPressMenu.TANK_X,topPos+PlasticPressMenu.TANK_Y,
               PlasticPressGuiLayout.SCALE_U,PlasticPressGuiLayout.SCALE_V,PlasticPressMenu.TANK_W,PlasticPressMenu.TANK_H,256,256);
        g.flush();
        RenderSystem.disableBlend();
        int cols=Math.max(0,Math.min(PlasticPressMenu.FLOW_W,menu.progress()*PlasticPressMenu.FLOW_W/1000));
        if(cols>0)sprite(g,TEXTURE,leftPos+PlasticPressMenu.FLOW_X,topPos+PlasticPressMenu.FLOW_Y,
                PlasticPressGuiLayout.PROGRESS_U,PlasticPressGuiLayout.PROGRESS_V,cols,PlasticPressMenu.FLOW_H,256,256);

        int first=row()*PlasticPressGuiLayout.COLUMNS;
        int hover=PlasticPressGuiLayout.recipeAt(mx-leftPos,my-topPos,row(),menu.recipeCount());
        int visible=PlasticPressGuiLayout.COLUMNS*PlasticPressGuiLayout.VISIBLE_ROWS;
        for(int i=0;i<visible&&first+i<menu.recipeCount();i++){
            int index=first+i,x=leftPos+PlasticPressGuiLayout.cellX(i),y=topPos+PlasticPressGuiLayout.cellY(i);
            ItemStack stack=menu.recipeStack(index);if(stack.isEmpty())continue;
            // Do not tint the item; the recipe stack is already the actual chosen-color variant.
            sprite(g,TEXTURE,x,y,PlasticPressGuiLayout.SLOT_U,PlasticPressGuiLayout.SLOT_V,
                PlasticPressGuiLayout.SLOT_SIZE,PlasticPressGuiLayout.SLOT_SIZE,256,256);
            if(index==menu.selectedRecipe())color(g,x+1,y+1,16,16,0x8062a645);
            else if(index==hover)color(g,x+1,y+1,16,16,0x40ffffff);
            item(g,stack,x+1,y+1);
            if(menu.needsAdditive(index))color(g,x+15,y+1,2,2,0xffb64040);
        }
        int sx=leftPos+PlasticPressGuiLayout.SCROLL_X,sy=topPos+PlasticPressGuiLayout.thumbY(row(),menu.recipeCount());
        int sw=PlasticPressGuiLayout.SCROLL_WIDTH,sh=PlasticPressGuiLayout.THUMB_HEIGHT;
        boolean scrollable=PlasticPressGuiLayout.maxRows(menu.recipeCount())>0;
        // Use Minecraft's unmodified stonecutter thumb; the custom artwork keeps its track.
        sprite(g,ResourceLocation.fromNamespaceAndPath("minecraft","textures/gui/sprites/container/stonecutter/"+(scrollable?"scroller.png":"scroller_disabled.png")),sx,sy,0,0,sw,sh,sw,sh);
    }
    private void hoverPanel(GuiGraphics g,int mx,int my){
        double x=mx-leftPos,y=my-topPos;
        if(!menu.getCarried().isEmpty())return;
        if(PlasticPressMenu.tankAt(x,y)){
            int n=menu.amount();
            String amount=n%DistillerStorage.UNIT==0?Integer.toString(n/DistillerStorage.UNIT):String.format(java.util.Locale.ROOT,"%.2f",n/(double)DistillerStorage.UNIT);
            tooltip(g,List.of(Component.translatable("gui.buildcraftpetroleum.plastic_press.liquid_plastic"),
                    Component.translatable("gui.buildcraftpetroleum.distiller.amount",amount,DistillerStorage.CAPACITY_MB)),mx,my);
            return;
        }
        if(PlasticPressGuiLayout.inside(x,y,PlasticPressMenu.FLOW_X,PlasticPressMenu.FLOW_Y,PlasticPressMenu.FLOW_W,PlasticPressMenu.FLOW_H)){
            tooltip(g,List.of(Component.translatable("gui.buildcraftpetroleum.distiller.progress",menu.progress()/10)),mx,my);
            return;
        }
        int recipe=PlasticPressGuiLayout.recipeAt(x,y,row(),menu.recipeCount());
        if(recipe>=0){
            ItemStack stack=menu.recipeStack(recipe);if(stack.isEmpty())return;
            List<Component> lines=new ArrayList<>();
            lines.add(stack.getHoverName());lines.add(Component.translatable("gui.buildcraftpetroleum.plastic_press.liquid_cost",PlasticPressRecipes.plasticCostMb(recipe)));
            if(PlasticPressRecipes.requiresObsidian(recipe))lines.add(Component.translatable("gui.buildcraftpetroleum.plastic_press.obsidian_cost",PlasticPressRecipes.obsidianCost(recipe)));
            if(!PlasticPressRecipes.acceptsDye(recipe))lines.add(Component.translatable("gui.buildcraftpetroleum.plastic_press.not_colorable"));
            if(recipe==menu.selectedRecipe())lines.add(Component.translatable("gui.buildcraftpetroleum.plastic_press.clear_selection"));
            tooltip(g,lines,mx,my);return;
        }
        if(!menu.getSlot(PlasticPressMenu.DYE_SLOT).hasItem()&&PlasticPressGuiLayout.inside(x,y,PlasticPressMenu.DYE_X,PlasticPressMenu.DYE_Y,16,16))
            tooltip(g,List.of(Component.translatable("gui.buildcraftpetroleum.plastic_press.dye")),mx,my);
        else if(!menu.getSlot(PlasticPressMenu.ADDITIVE_SLOT).hasItem()&&PlasticPressGuiLayout.inside(x,y,PlasticPressMenu.ADDITIVE_X,PlasticPressMenu.ADDITIVE_Y,16,16))
            tooltip(g,List.of(Component.translatable("gui.buildcraftpetroleum.plastic_press.additive")),mx,my);
    }
    private void sendButton(int button){if(minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,button);}
    private boolean panelClick(double mx,double my,int button){
        double x=mx-leftPos,y=my-topPos;
        if(PlasticPressMenu.tankAt(x,y)&&(button==0||button==1)){
            if(!menu.getCarried().isEmpty())sendButton(PlasticPressMenu.TANK_BUTTON);
            return true;
        }
        if(PlasticPressGuiLayout.scrollbarAt(x,y)&&button==0){
            if(PlasticPressGuiLayout.maxRows(menu.recipeCount())>0){
                draggingScrollbar=true;scrollRow=PlasticPressGuiLayout.dragRow(y,menu.recipeCount());
            }
            return true;
        }
        if(PlasticPressGuiLayout.gridAt(x,y)&&(button==0||button==1)){
            int recipe=PlasticPressGuiLayout.recipeAt(x,y,row(),menu.recipeCount());
            if(recipe>=0&&menu.getCarried().isEmpty()&&!menu.recipeStack(recipe).isEmpty()){
                if(button==0)sendButton(PlasticPressMenu.RECIPE_BUTTON_FIRST+recipe);
                else if(recipe==menu.selectedRecipe())sendButton(PlasticPressMenu.CLEAR_BUTTON);
            }
            return true;
        }
        return false;
    }
    private boolean panelDrag(double my,int button){
        if(!draggingScrollbar||button!=0)return false;
        scrollRow=PlasticPressGuiLayout.dragRow(my-topPos,menu.recipeCount());return true;
    }
    private boolean panelRelease(int button){if(button==0&&draggingScrollbar){draggingScrollbar=false;return true;}return false;}
    private boolean panelScroll(double mx,double my,double delta){
        double x=mx-leftPos,y=my-topPos;
        if(!PlasticPressGuiLayout.gridAt(x,y)&&!PlasticPressGuiLayout.scrollbarAt(x,y))return false;
        if(PlasticPressGuiLayout.maxRows(menu.recipeCount())==0)return false;
        scrollRow=PlasticPressGuiLayout.wheelRow(scrollRow,delta,menu.recipeCount());return true;
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mx,int my){drawPanel(g,mx,my);}
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){g.drawString(font,title,(imageWidth-font.width(title))/2,5,0x404040,false);}
    @Override public void render(GuiGraphics g,int mx,int my,float delta){super.render(g,mx,my,delta);renderTooltip(g,mx,my);hoverPanel(g,mx,my);}
    @Override public boolean mouseClicked(double x,double y,int button){return panelClick(x,y,button)||super.mouseClicked(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return panelDrag(y,button)||super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){return panelRelease(button)||super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){return panelScroll(x,y,dy)||super.mouseScrolled(x,y,dx,dy);}
}
