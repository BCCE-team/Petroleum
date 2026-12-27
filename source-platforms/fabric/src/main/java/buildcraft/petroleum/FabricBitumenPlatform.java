package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.InsideBlockEffectType;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.MapColor;

final class FabricBitumenPlatform {
    private FabricBitumenPlatform() {}

    static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Petroleum.ID, path);
    }

    static BucketItem bucket(FlowingFluid fluid, String phaseId) {
        return new BucketItem(fluid, new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(phaseId + "_bucket")))
                .stacksTo(1).craftRemainder(Items.BUCKET));
    }

    static LiquidBlock block(FlowingFluid fluid, String phaseId) {
        return new LiquidBlock(fluid, BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(phaseId)))

                .speedFactor(LiquidSurfaceSpeed.NEUTRAL).mapColor(MapColor.COLOR_BLACK).replaceable().noCollision().strength(100.0F).noLootTable().liquid()) {
            @Override
            protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                    InsideBlockEffectApplier effects, boolean submerged) {
                entity.makeStuckInBlock(state, Bitumen.CONTACT_DRAG);
                if (Bitumen.BOILING_ID.equals(phaseId)) {
                    effects.apply(InsideBlockEffectType.CLEAR_FREEZE);
                    effects.apply(InsideBlockEffectType.LAVA_IGNITE);
                    effects.runAfter(InsideBlockEffectType.LAVA_IGNITE, Entity::lavaHurt);
                }
            }
        };
    }
}
