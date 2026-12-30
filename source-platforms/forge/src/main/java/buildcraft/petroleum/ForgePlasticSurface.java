package buildcraft.petroleum;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Petroleum.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class ForgePlasticSurface {
    private static final ModelProperty<FaceLists> SURFACE = new ModelProperty<>();

    private ForgePlasticSurface() {}

    private static ResourceLocation surfaceModel(PlasticBlocks.Variant variant) {
        return new ResourceLocation(Petroleum.ID, "block/"
                + new PlasticBlocks.Variant(variant.material(), PlasticBlocks.Shape.BLOCK, variant.color()).id() + "_surface");
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var variant : PlasticBlocks.ALL) {
            if (variant.material().transparent && variant.shape() == PlasticBlocks.Shape.BLOCK) {
                event.register(surfaceModel(variant));
            }
        }
    }

    static void bake(Map<ResourceLocation, BakedModel> models) {
        Map<String, QuadBank> shapes = new HashMap<>();
        Map<ResourceLocation, QuadBank> banks = new HashMap<>();
        for (var variant : PlasticBlocks.ALL) {
            if (!PlasticSurface.usesMesh(variant)) continue;
            var surface = surfaceModel(variant);
            if (models.containsKey(surface)) {
                shapes.put(variant.id(), banks.computeIfAbsent(surface,
                        id -> new QuadBank(models.get(id).getParticleIcon())));
            }
        }
        models.replaceAll((id, model) -> {
            if (id instanceof ModelResourceLocation modelId && id.getNamespace().equals(Petroleum.ID)
                    && !modelId.getVariant().equals("inventory")) {
                var bank = shapes.get(id.getPath());
                if (bank != null) return new SurfaceModel(model, bank);
            }
            return model;
        });
    }

    private static final class SurfaceModel extends BakedModelWrapper<BakedModel> {
        private final QuadBank bank;

        SurfaceModel(BakedModel model, QuadBank bank) {
            super(model);
            this.bank = bank;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return !PlasticRenderSettings.doubleSided() && super.useAmbientOcclusion();
        }

        @Override
        public boolean useAmbientOcclusion(BlockState state) {
            return !PlasticRenderSettings.doubleSided() && super.useAmbientOcclusion(state);
        }

        @Override
        public boolean useAmbientOcclusion(BlockState state, RenderType renderType) {
            return !PlasticRenderSettings.doubleSided() && super.useAmbientOcclusion(state, renderType);
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            // PlasticSurface already removes the occupied half-cell faces of
            // adjacent transparent plastic. Do not let Forge cull the resulting
            // shell a second time. In particular, the directional flat-light
            // path samples the *opaque neighbor's* light for BOTH windings,
            // even if Block.shouldRenderFace was overridden to return true.
            // The general list instead computes light per quad from its own
            // geometry and normal, including the inward-facing surface.
            boolean enhanced = PlasticRenderSettings.doubleSided();
            var lists = new FaceLists();
            PlasticSurface.emit(level, pos, state, (face, cell, frame, cull) -> {
                var quads = lists.get(enhanced ? null : cull);
                quads.add(bank.get(face, cell, frame));
                if (enhanced) quads.add(bank.getReverse(face, cell, frame));
            });
            return modelData.derive().with(SURFACE, lists).build();
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType layer) {
            var lists = data.get(SURFACE);
            return lists == null ? super.getQuads(state, side, random, data, layer) : lists.get(side);
        }
    }

    private static final class FaceLists {
        private final List<List<BakedQuad>> lists = new ArrayList<>(7);

        FaceLists() {
            for (int face = 0; face < 7; face++) lists.add(new ArrayList<>(4));
        }

        List<BakedQuad> get(Direction face) {
            return lists.get(face == null ? 6 : face.ordinal());
        }
    }

    private static final class QuadBank {
        private final BakedQuad[] quads = new BakedQuad[6 * 8 * 16];
        private final BakedQuad[] reversed = PlasticRenderSettings.doubleSided() ? new BakedQuad[6 * 8 * 16] : null;

        QuadBank(TextureAtlasSprite sprite) {
            for (Direction face : Direction.values()) {
                for (int cell = 0; cell < 8; cell++) {
                    for (int frame = 0; frame < 16; frame++) {
                        int index = index(face, cell, frame);
                        quads[index] = bake(sprite, face, cell, frame);
                        if (reversed != null) reversed[index] = reverse(quads[index], sprite, face);
                    }
                }
            }
        }

        BakedQuad get(Direction face, int cell, int frame) {
            return quads[index(face, cell, frame)];
        }

        BakedQuad getReverse(Direction face, int cell, int frame) {
            return reversed[index(face, cell, frame)];
        }

        // Reverse the winding and normal while retaining vertex UVs. Move the
        // inward face 1/1024 block away from the coplanar exterior face.
        // Both quads are in the geometry-filtered, non-directional list.
        private static BakedQuad reverse(BakedQuad original, TextureAtlasSprite sprite, Direction face) {
            int[] source = original.getVertices();
            int[] vertices = new int[source.length];
            int stride = source.length / 4;
            final float inset = 1F / 1024F;
            for (int vertex = 0; vertex < 4; vertex++) {
                int offset = vertex * stride;
                System.arraycopy(source, ((4 - vertex) & 3) * stride, vertices, offset, stride);
                vertices[offset] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset]) - face.getStepX() * inset);
                vertices[offset + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 1]) - face.getStepY() * inset);
                vertices[offset + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(vertices[offset + 2]) - face.getStepZ() * inset);
            }
            ForgeHooksClient.fillNormal(vertices, face.getOpposite());
            return new BakedQuad(vertices, -1, face.getOpposite(), sprite, false);
        }

        private static int index(Direction face, int cell, int frame) {
            return (face.ordinal() * 8 + cell) * 16 + frame;
        }

        private static BakedQuad bake(TextureAtlasSprite sprite, Direction face, int cell, int frame) {
            float minX = PlasticSurface.cellX(cell) * 0.5F;
            float minY = PlasticSurface.cellY(cell) * 0.5F;
            float minZ = PlasticSurface.cellZ(cell) * 0.5F;
            int tile = PlasticSurface.tile(face, cell, frame);
            float minU = (tile % 8) * 2F + 0.5F;
            float minV = (tile / 8) * 2F + 0.5F;
            int[] vertices = new int[32];
            var winding = FaceInfo.fromFacing(face);
            for (int vertex = 0; vertex < 4; vertex++) {
                var corner = winding.getVertexInfo(vertex);
                int offset = vertex * 8;
                vertices[offset] = Float.floatToRawIntBits(minX + (corner.xFace == FaceInfo.Constants.MAX_X ? 0.5F : 0F));
                vertices[offset + 1] = Float.floatToRawIntBits(minY + (corner.yFace == FaceInfo.Constants.MAX_Y ? 0.5F : 0F));
                vertices[offset + 2] = Float.floatToRawIntBits(minZ + (corner.zFace == FaceInfo.Constants.MAX_Z ? 0.5F : 0F));
                vertices[offset + 3] = -1;
                vertices[offset + 4] = Float.floatToRawIntBits(sprite.getU(minU + (vertex >= 2 ? 1F : 0F)));
                vertices[offset + 5] = Float.floatToRawIntBits(sprite.getV(minV + (vertex == 1 || vertex == 2 ? 1F : 0F)));
            }
            ForgeHooksClient.fillNormal(vertices, face);
            return new BakedQuad(vertices, -1, face, sprite, !PlasticRenderSettings.doubleSided());
        }
    }
}
