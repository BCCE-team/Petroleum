package buildcraft.petroleum;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

final class PlasticPressRenderer implements BlockEntityRenderer<AtmosphericDistillerPortEntity,PlasticPressRenderer.State> {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath(Petroleum.ID,"textures/"+DistillerPreviewMesh.PRESS_TEXTURE+".png");
    PlasticPressRenderer(BlockEntityRendererProvider.Context context) {}

    static final class State extends BlockEntityRenderState {
        PlasticPressRenderFrame frame;
        final ItemStackRenderState product=new ItemStackRenderState();
    }
    @Override public State createRenderState(){return new State();}
    @Override public void extractRenderState(AtmosphericDistillerPortEntity tile,State state,float partialTick,
            Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
        BlockEntityRenderState.extractBase(tile,state,overlay);
        state.frame=PlasticPressRenderFrame.capture(tile,partialTick);
        state.product.clear();
        if(state.frame!=null&&!state.frame.product().isEmpty()){
            Minecraft.getInstance().getItemModelResolver().updateForTopItem(state.product,state.frame.product(),
                    ItemDisplayContext.NONE,tile.getLevel(),null,0);
        }
    }

    @Override public void submit(State state,PoseStack pose,SubmitNodeCollector collector,CameraRenderState camera){
        var frame=state.frame;
        if(frame==null)return;
        int light=state.lightCoords;
        collector.submitCustomGeometry(pose,RenderTypes.entitySolid(TEXTURE),(transform,vertices)->
                frame.geometry((x,y,z,u,v,nx,ny,nz)->vertices.addVertex(transform,x,y,z).setColor(0xFFFFFFFF)
                    .setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(transform,nx,ny,nz)));
        if(!state.product.isEmpty()){
            pose.pushPose();
            try{
                pose.translate(frame.itemLocalX(),frame.itemLocalY(),frame.itemLocalZ());
                pose.mulPose(new Matrix4f().rotationY((float)Math.toRadians(frame.rotationDegrees())));
                float scale=frame.sample().itemScale();
                pose.scale(scale,scale,scale);
                state.product.submit(pose,collector,light,OverlayTexture.NO_OVERLAY,0);
            }finally{pose.popPose();}
        }
    }

    // The energy port is not at the centre of the machine. Prevent a one-block
    // frustum box from hiding the moving parts while the chamber remains visible.
    @Override public boolean shouldRenderOffScreen(){return true;}
    @Override public boolean shouldRender(AtmosphericDistillerPortEntity tile,Vec3 camera){
        return PlasticPressRenderFrame.controller(tile)&&tile.getBlockPos().distToCenterSqr(camera)<64*64;
    }
}
