package buildcraft.petroleum;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class DistillerGhostModern {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum", "textures/block/atmospheric_distiller_atlas.png");
    private static final Identifier CRACKER_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum", "textures/block/cracking_unit.png");
    private static final Identifier POLYMERIZER_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/block/polymerization_unit.png");
    private static final Identifier PRESS_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/block/plastic_press.png");
    private static final Identifier PURIFIER_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/block/fuel_purifier.png");
    private static final Identifier VACUUM_TEXTURE = Identifier.fromNamespaceAndPath("buildcraftpetroleum","textures/block/vacuum_distiller.png");
    private static ClientLevel previousLevel;

    private DistillerGhostModern() {}

    public static boolean hides(BlockPos pos) {
        return DistillerClientPreview.hides(pos);
    }

    static void tick() {
        BlockPos old = DistillerClientPreview.origin();
        MachineLayout oldLayout=DistillerClientPreview.layout(); Direction oldFacing=DistillerClientPreview.facing();
        ClientLevel level = Minecraft.getInstance().level;
        DistillerClientPreview.tick();
        BlockPos now = DistillerClientPreview.origin();
        if (previousLevel != level || !java.util.Objects.equals(old, now) || oldLayout!=DistillerClientPreview.layout() || oldFacing!=DistillerClientPreview.facing()) {
            DistillerPreviewOcclusion.invalidate();
            if (previousLevel == level) dirty(level, old);
            dirty(level, now);
        }
        previousLevel = level;
    }

    private static void dirty(ClientLevel level, BlockPos p) {
        if (level != null && p != null) {
            level.setSectionRangeDirty((p.getX()-1)>>4, (p.getY()-1)>>4, (p.getZ()-1)>>4,
                    (p.getX()+6)>>4, (p.getY()+8)>>4, (p.getZ()+6)>>4);
        }
    }

    static void submit(PoseStack stack, SubmitNodeCollector submits, Vec3 camera) {
        BlockPos origin = DistillerClientPreview.origin();
        if (origin == null) return;
        Direction facing = DistillerClientPreview.facing();
        MachineLayout layout=DistillerClientPreview.layout();
        stack.pushPose();
        stack.translate(origin.getX()-camera.x, origin.getY()-camera.y, origin.getZ()-camera.z);
        submits.submitCustomGeometry(stack, RenderTypes.entityTranslucentEmissive(layout==MachineLayout.VACUUM?VACUUM_TEXTURE:layout==MachineLayout.PURIFIER?PURIFIER_TEXTURE:layout==MachineLayout.PRESS?PRESS_TEXTURE:layout==MachineLayout.POLYMERIZER?POLYMERIZER_TEXTURE:layout==MachineLayout.CRACKER?CRACKER_TEXTURE:TEXTURE), (pose, consumer) -> body(pose, consumer, facing,layout));
        submits.submitCustomGeometry(stack, RenderTypes.linesTranslucent(), (pose,consumer)->outline(pose,consumer,layout,facing));
        stack.popPose();
    }

    static void draw(PoseStack stack, MultiBufferSource.BufferSource buffers, Vec3 camera) {
        BlockPos origin = DistillerClientPreview.origin();
        if (origin == null) return;
        Direction facing = DistillerClientPreview.facing();
        MachineLayout layout=DistillerClientPreview.layout();
        stack.pushPose();
        stack.translate(origin.getX()-camera.x, origin.getY()-camera.y, origin.getZ()-camera.z);
        var bodyType = RenderTypes.entityTranslucentEmissive(layout==MachineLayout.VACUUM?VACUUM_TEXTURE:layout==MachineLayout.PURIFIER?PURIFIER_TEXTURE:layout==MachineLayout.PRESS?PRESS_TEXTURE:layout==MachineLayout.POLYMERIZER?POLYMERIZER_TEXTURE:layout==MachineLayout.CRACKER?CRACKER_TEXTURE:TEXTURE);
        body(stack.last(), buffers.getBuffer(bodyType), facing,layout);
        buffers.endBatch(bodyType);
        var lineType = RenderTypes.linesTranslucent();
        outline(stack.last(), buffers.getBuffer(lineType),layout,facing);
        buffers.endBatch(lineType);
        stack.popPose();
    }

    private static void body(PoseStack.Pose pose, VertexConsumer consumer, Direction facing,MachineLayout layout) {
        float[] v = DistillerPreviewMesh.vertices(layout);
        for (int i=0; i+19<v.length; i+=20) {
            float[] xyz = new float[12];
            for (int j=0; j<4; j++) {
                int k=i+j*5;
                xyz[j*3]=layout.rotateX(v[k], v[k+2], facing);
                xyz[j*3+1]=v[k+1];
                xyz[j*3+2]=layout.rotateZ(v[k],v[k+2],facing);
            }
            float ax=xyz[3]-xyz[0], ay=xyz[4]-xyz[1], az=xyz[5]-xyz[2];
            float bx=xyz[6]-xyz[0], by=xyz[7]-xyz[1], bz=xyz[8]-xyz[2];
            float nx=ay*bz-az*by, ny=az*bx-ax*bz, nz=ax*by-ay*bx;
            float length=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            if (length==0) continue;
            for (int j=0; j<4; j++) {
                int k=i+j*5;
                consumer.addVertex(pose, xyz[j*3],xyz[j*3+1],xyz[j*3+2])
                    .setColor(150,225,255,140).setUv(v[k+3],v[k+4])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0)
                    .setNormal(pose,nx/length,ny/length,nz/length);
            }
        }
    }

    private static void outline(PoseStack.Pose pose,VertexConsumer consumer,MachineLayout layout,Direction facing) {
        float lo=-0.006f,xhi=layout.worldWidth(facing)+0.006f,yhi=layout.height+0.006f,zhi=layout.worldDepth(facing)+0.006f;
        for(float x:new float[]{lo,xhi}) for(float z:new float[]{lo,zhi}) line(pose,consumer,x,lo,z,x,yhi,z);
        for(float y:new float[]{lo,yhi}) {
            for(float z:new float[]{lo,zhi}) line(pose,consumer,lo,y,z,xhi,y,z);
            for(float x:new float[]{lo,xhi}) line(pose,consumer,x,y,lo,x,y,zhi);
        }
    }

    private static void line(PoseStack.Pose pose, VertexConsumer consumer,float x,float y,float z,float x2,float y2,float z2) {
        float nx=x2-x, ny=y2-y, nz=z2-z;
        float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
        consumer.addVertex(pose,x,y,z).setColor(255,255,255,240).setNormal(pose,nx/len,ny/len,nz/len).setLineWidth(2);
        consumer.addVertex(pose,x2,y2,z2).setColor(255,255,255,240).setNormal(pose,nx/len,ny/len,nz/len).setLineWidth(2);
    }

    interface Fill { void fill(int x,int y,int x2,int y2,int color); }

    static void hud(int width, int height, Fill fill) {
        float progress=DistillerClientPreview.progress();
        if (progress<=0 || Minecraft.getInstance().options.hideGui) return;
        int cx=width/2, cy=height/2;
        for(int dy=-14;dy<=14;dy++) for(int dx=-14;dx<=14;dx++) {
            int r2=dx*dx+dy*dy;
            if(r2<11*11||r2>14*14) continue;
            double angle=Math.atan2(dx,-dy);
            if(angle<0) angle+=Math.PI*2;
            boolean filled=angle <= progress*Math.PI*2;
            fill.fill(cx+dx,cy+dy,cx+dx+1,cy+dy+1,filled?0xFFF0FAFF:0xA0405060);
        }
    }
}
