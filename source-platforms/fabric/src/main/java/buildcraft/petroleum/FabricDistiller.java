package buildcraft.petroleum;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;

final class FabricDistiller {
    private FabricDistiller() {}

    static void register() {
        String name = "atmospheric_distiller_part";
        var props = FabricAsphaltIds.blockProperties(name, BlockBehaviour.Properties.of());
        var block = Registry.register(BuiltInRegistries.BLOCK, FabricBitumenPlatform.id(name), new AtmosphericDistillerBlock(props));
        FabricDistillerPorts.register(block);
        var menu=Registry.register(BuiltInRegistries.MENU,FabricBitumenPlatform.id("atmospheric_distiller"),DistillerMenu.createType());
        DistillerMenu.bind(()->menu);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) ->
                !MultiblockIntegrity.isProtected(state));
        UseBlockCallback.EVENT.register((player, level, hand, hit) ->
                DistillerConstruction.use(level, player, hit.getBlockPos(), hand, hit.getDirection()));
    }
}
