package buildcraft.petroleum;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class DistillerHoldAccess {
    private DistillerHoldAccess() {}

    static ServerLevel level(ServerPlayer player) { return (ServerLevel) player.level(); }
    static double reach(ServerPlayer player) { return player.isCreative() ? 5.0 : 4.5; }
}
