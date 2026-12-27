package buildcraft.petroleum;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
final class DistillerScreen extends AbstractContainerScreen<DistillerMenu> {
    private static final ResourceLocation TEXTURE=new ResourceLocation("buildcraftpetroleum","textures/gui/atmospheric_distiller.png");
    DistillerScreen(DistillerMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=176;imageHeight=205;
    }
    private static ResourceLocation fluidTexture(String id){
        String product=DistillerProcessing.productId(id);
        if(product!=null)return new ResourceLocation("buildcraftpetroleum","textures/blocks/fluids/"+product+"/still.png");
        String phase=id.endsWith("_heat_2")?"searing":id.endsWith("_heat_1")?"hot":"cool";
        return new ResourceLocation("buildcraftenergy","textures/blocks/fluids/oil/"+phase+"_still.png");
    }
    private void drawPanel(PoseStack g){
        RenderSystem.setShaderTexture(0,TEXTURE);blit(g,leftPos,topPos,0,0,176,205);
        for(int i=0;i<6;i++){
            int amount=menu.amount(i);if(amount<=0)continue;
            int h=Math.max(1,Math.min(38,(int)((long)amount*38/DistillerStorage.CAPACITY)));
            int x=leftPos+DistillerMenu.X[i],bottom=topPos+DistillerMenu.Y[i]+38;
            var fluid=menu.fluid(i);var id=DistillerRegistry.name(fluid);var texture=fluidTexture(id);
            var fraction=PetroleumFraction.byFluidId(id);
            boolean gas=fraction!=null&&fraction.isGas();
            if(gas){
                // BCCE tanks use reversed Y bounds for lighter-than-air contents.
                // Use its registered still sprite (including animation and tint).
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                buildcraft.lib.client.render.fluid.FluidRenderer.drawFluidForGui(fluid,x,bottom-38+h,x+16,bottom-38,g.last());
                RenderSystem.disableBlend();
            }else if(DistillerRegistry.isOil(fluid)||DistillerProcessing.productId(id)!=null){
                RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
                for(int offset=0;offset<h;offset+=16){int rows=Math.min(16,h-offset);
                    RenderSystem.setShaderTexture(0,texture);blit(g,x,bottom-offset-rows,0,16-rows,16,rows,16,512);
                }
                RenderSystem.disableBlend();
            }else{fill(g,x,bottom-h,x+16,bottom,0xff343434);}
        }
        // Draw the scale from the top-right of the atlas above every tank, even when empty.
        RenderSystem.setShaderTexture(0,TEXTURE);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        for(int i=0;i<6;i++){blit(g,leftPos+DistillerMenu.X[i],topPos+DistillerMenu.Y[i],239,0,17,39);}
        RenderSystem.disableBlend();
        // The supplied atlas contains the active flow overlay at (0,231), aligned with (12,54).
        int rows=Math.min(25,Math.max(0,menu.progress()*25/1000));
        if(rows>0){RenderSystem.setShaderTexture(0,TEXTURE);blit(g,leftPos+12,topPos+54,0,231,152,rows);}
    }
    private List<Component> tankTooltip(int i){
        var label=i==0?Component.translatable("gui.buildcraftpetroleum.distiller.input"):Component.translatable("gui.buildcraftpetroleum.distiller.output",i);
        var f=menu.fluid(i);
        var product=DistillerProcessing.productId(DistillerRegistry.name(f));
        var name=menu.amount(i)==0||f==Fluids.EMPTY?Component.translatable("gui.buildcraftpetroleum.distiller.empty")
                :product!=null?Component.translatable("fluid_type.buildcraftpetroleum."+product):new ItemStack(DistillerRegistry.bucket(f)).getHoverName();
        int n=menu.amount(i);
        String amount=n%DistillerStorage.UNIT==0?Integer.toString(n/DistillerStorage.UNIT):String.format(java.util.Locale.ROOT,"%.2f",n/(double)DistillerStorage.UNIT);
        return List.of(label,name,Component.translatable("gui.buildcraftpetroleum.distiller.amount",amount,DistillerStorage.CAPACITY_MB));
    }
    private void tankHover(PoseStack g,int mx,int my){
        int i=DistillerMenu.tankAt(mx-leftPos,my-topPos);
        if(i>=0){renderComponentTooltip(g,tankTooltip(i),mx,my);}
        else if(mx>=leftPos+12&&mx<leftPos+164&&my>=topPos+54&&my<topPos+79){renderComponentTooltip(g,List.of(Component.translatable("gui.buildcraftpetroleum.distiller.progress",menu.progress()/10)),mx,my);}
    }
    private boolean tankClick(double x,double y,int button){
        int i=DistillerMenu.tankAt(x-leftPos,y-topPos);
        if(i>=0 && (button==0||button==1)){if(!menu.getCarried().isEmpty()&&minecraft.gameMode!=null)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,i);return true;}
        return false;
    }
    @Override protected void renderBg(PoseStack g,float delta,int mx,int my){drawPanel(g);}
    @Override protected void renderLabels(PoseStack g,int mx,int my){font.draw(g,title,(imageWidth-font.width(title))/2,5,0x404040);}
    @Override public void render(PoseStack g,int mx,int my,float delta){renderBackground(g);super.render(g,mx,my,delta);renderTooltip(g,mx,my);tankHover(g,mx,my);}
    @Override public boolean mouseClicked(double x,double y,int button){return tankClick(x,y,button)||super.mouseClicked(x,y,button);}
}
