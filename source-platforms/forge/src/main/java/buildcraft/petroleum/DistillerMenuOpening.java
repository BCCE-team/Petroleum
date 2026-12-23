package buildcraft.petroleum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
final class DistillerMenuOpening {
    static void open(ServerPlayer player, BlockPos origin,Direction facing,BlockPos clicked){
        var provider=DistillerMenu.provider(player,origin,facing,clicked);
        net.minecraftforge.network.NetworkHooks.openScreen(player,provider,buf->{});
    }
}
