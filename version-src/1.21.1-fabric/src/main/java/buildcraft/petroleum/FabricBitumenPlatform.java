package buildcraft.petroleum;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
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

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Petroleum.ID, path);
    }

    static BucketItem bucket(FlowingFluid fluid, String phaseId) {
        return new BucketItem(fluid, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET));
    }

    static LiquidBlock block(FlowingFluid fluid, String phaseId) {
        return new LiquidBlock(fluid, BlockBehaviour.Properties.of()
                .speedFactor(LiquidSurfaceSpeed.NEUTRAL).mapColor(MapColor.COLOR_BLACK).replaceable().noCollission().strength(100.0F).noLootTable().liquid()) {
            @Override
            public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                entity.makeStuckInBlock(state, Bitumen.CONTACT_DRAG);
                if (Bitumen.BOILING_ID.equals(phaseId)) {
                    entity.lavaHurt();
                }
            }
        };
    }
}
