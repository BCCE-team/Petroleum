package buildcraft.petroleum;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.renderer.block.model.ItemTransforms.TransformType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class PlasticPressRenderer implements BlockEntityRenderer<AtmosphericDistillerPortEntity> {
    private static final RenderType MATERIAL=RenderType.entityCutout(new ResourceLocation(Petroleum.ID,"textures/"+DistillerPreviewMesh.PRESS_TEXTURE+".png"));
    PlasticPressRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public void render(AtmosphericDistillerPortEntity tile,float partialTick,PoseStack pose,
                                 MultiBufferSource buffer,int light,int overlay) {
        var frame=PlasticPressRenderFrame.capture(tile,partialTick);
        if(frame==null)return;
        var vertices=buffer.getBuffer(MATERIAL);
        var transform=pose.last();
        frame.geometry((x,y,z,u,v,nx,ny,nz)->vertices.vertex(transform.pose(),x,y,z).color(255,255,255,255)
                .uv(u,v).overlayCoords(overlay).uv2(light).normal(transform.normal(),nx,ny,nz).endVertex());
        if(!frame.product().isEmpty()){
            pose.pushPose();
            try{
                pose.translate(frame.itemLocalX(),frame.itemLocalY(),frame.itemLocalZ());
                pose.mulPose(Vector3f.YP.rotationDegrees(frame.rotationDegrees()));
                float scale=frame.sample().itemScale();
                pose.scale(scale,scale,scale);
                Minecraft.getInstance().getItemRenderer().renderStatic(frame.product(),TransformType.NONE,
                        light,OverlayTexture.NO_OVERLAY,pose,buffer,0);
            }finally{pose.popPose();}
        }
    }
    @Override public boolean shouldRenderOffScreen(AtmosphericDistillerPortEntity tile){return PlasticPressRenderFrame.controller(tile);}
    @Override public boolean shouldRender(AtmosphericDistillerPortEntity tile,Vec3 camera){
        return PlasticPressRenderFrame.controller(tile) && tile.getBlockPos().distToCenterSqr(camera)<64*64;
    }
    // Forge/NeoForge use this expanded bounding box; vanilla uses off-screen registration.
    public AABB getRenderBoundingBox(AtmosphericDistillerPortEntity tile){
        if(!PlasticPressRenderFrame.controller(tile))return new AABB(tile.getBlockPos());
        var facing=tile.getBlockState().getValue(AtmosphericDistillerBlock.FACING);
        var origin=MachineLayout.PRESS.originOf(tile.getBlockPos(),MachineLayout.PRESS.energyPart,facing);
        return new AABB(origin.getX(),origin.getY(),origin.getZ(),
                origin.getX()+MachineLayout.PRESS.worldWidth(facing),origin.getY()+MachineLayout.PRESS.height,
                origin.getZ()+MachineLayout.PRESS.worldDepth(facing));
    }
}
