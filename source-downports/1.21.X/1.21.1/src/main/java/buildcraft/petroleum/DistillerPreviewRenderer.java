package buildcraft.petroleum;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public final class DistillerPreviewRenderer {
    private static final RenderType GHOST = RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath(Petroleum.ID, "textures/"+DistillerPreviewMesh.TEXTURE+".png"));

    // A render-type-local depth policy avoids touching global render state outside
    // this batch. The normal depth-tested path is used when vanilla mesh concealment works.
    private static final RenderType XRAY = new RenderType("petroleum_distiller_preview_xray",
        GHOST.format(), GHOST.mode(), GHOST.bufferSize(), false, true,
        () -> {
            GHOST.setupRenderState();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
        },
        () -> {
            GHOST.clearRenderState();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
        }) {};

    private DistillerPreviewRenderer() {}

    public static boolean hides(BlockPos pos) {
        return DistillerClientPreview.hides(pos);
    }

    static void tick() {
        BlockPos old = DistillerClientPreview.origin();
        DistillerClientPreview.tick();
        BlockPos current = DistillerClientPreview.origin();
        if (!java.util.Objects.equals(old, current)) {
            DistillerPreviewOcclusion.invalidate();
            invalidate(old);
            invalidate(current);
        }
    }

    private static void invalidate(BlockPos pos) {
        Minecraft client = Minecraft.getInstance();
        if (pos == null || client.level == null) return;
        // A one-block margin recompiles neighbouring faces which become visible.
        client.levelRenderer.setBlocksDirty(pos.getX()-1, pos.getY()-1, pos.getZ()-1,
                pos.getX()+4, pos.getY()+8, pos.getZ()+4);
    }

    static void render(PoseStack pose, Camera camera) {
        BlockPos pos = DistillerClientPreview.origin();
        if (pos == null || pose == null) return;
        Direction facing = DistillerClientPreview.facing();
        Vec3 eye = camera.getPosition();
        pose.pushPose();
        try {
            pose.translate(pos.getX()-eye.x, pos.getY()-eye.y, pos.getZ()-eye.z);
            var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
            RenderType type = DistillerPreviewOcclusion.concealed(pos) ? GHOST : XRAY;
            VertexConsumer ghost = buffer.getBuffer(type);
            float[] data = DistillerPreviewMesh.VERTICES;
            for (int i=0; i<data.length; i+=20) {
                // Quad normal is derived after applying facing rotation.
                float ax=x(data[i+5],data[i+7],facing)-x(data[i],data[i+2],facing);
                float ay=data[i+6]-data[i+1];
                float az=z(data[i+5],data[i+7],facing)-z(data[i],data[i+2],facing);
                float bx=x(data[i+10],data[i+12],facing)-x(data[i],data[i+2],facing);
                float by=data[i+11]-data[i+1];
                float bz=z(data[i+10],data[i+12],facing)-z(data[i],data[i+2],facing);
                float nx=ay*bz-az*by, ny=az*bx-ax*bz, nz=ax*by-ay*bx;
                float norm=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
                if (norm>0) { nx/=norm; ny/=norm; nz/=norm; }
                for (int j=i;j<i+20;j+=5) {
                    ghost.addVertex(pose.last().pose(), x(data[j],data[j+2],facing), data[j+1], z(data[j],data[j+2],facing))
                        .setColor(.72f,.92f,1f,.68f).setUv(data[j+3],data[j+4]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(),nx,ny,nz);
                }
            }
            buffer.endBatch(type);
            VertexConsumer lines = buffer.getBuffer(RenderType.lines());
            LevelRenderer.renderLineBox(pose, lines, -.002, -.002, -.002, 4.002, 8.002, 4.002,
                1, 1, 1, .95f);
            buffer.endBatch(RenderType.lines());
        } finally {
            pose.popPose();
        }
    }

    private static float x(float x,float z,Direction dir) {
        return switch (dir) {
            case EAST -> 4-z; case SOUTH -> 4-x; case WEST -> z; default -> x;
        };
    }

    private static float z(float x,float z,Direction dir) {
        return switch (dir) {
            case EAST -> x; case SOUTH -> 4-z; case WEST -> 4-x; default -> z;
        };
    }

    // Draw the same small circular meter at each GUI scale, without obscuring crosshair.
    static void ring(int width,int height,PixelDraw draw) {
        float progress=DistillerClientPreview.progress();
        if (progress<=0 || Minecraft.getInstance().options.hideGui) return;
        int cx=width/2, cy=height/2;
        for (int i=0;i<96;i++) {
            double angle=2*Math.PI*i/96-Math.PI/2;
            int x=cx+(int)Math.round(11*Math.cos(angle)), y=cy+(int)Math.round(11*Math.sin(angle));
            draw.fill(x-1,y-1,x+1,y+1, 0x80404040);
        }
        for (int i=0;i<Math.round(96*progress);i++) {
            double angle=2*Math.PI*i/96-Math.PI/2;
            int x=cx+(int)Math.round(11*Math.cos(angle)), y=cy+(int)Math.round(11*Math.sin(angle));
            draw.fill(x-1,y-1,x+1,y+1,0xFFFFFFFF);
        }
    }

    @FunctionalInterface interface PixelDraw {
        void fill(int x1,int y1,int x2,int y2,int color);
    }
}
