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
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            var lists = new FaceLists();
            PlasticSurface.emit(level, pos, state, (face, cell, frame, cull) -> lists.get(cull).add(bank.get(face, cell, frame)));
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

        QuadBank(TextureAtlasSprite sprite) {
            for (Direction face : Direction.values()) {
                for (int cell = 0; cell < 8; cell++) {
                    for (int frame = 0; frame < 16; frame++) {
                        quads[index(face, cell, frame)] = bake(sprite, face, cell, frame);
                    }
                }
            }
        }

        BakedQuad get(Direction face, int cell, int frame) {
            return quads[index(face, cell, frame)];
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
            return new BakedQuad(vertices, -1, face, sprite, true);
        }
    }
}
