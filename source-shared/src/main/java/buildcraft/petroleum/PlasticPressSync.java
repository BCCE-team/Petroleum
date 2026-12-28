package buildcraft.petroleum;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Renderer snapshots travel as block-entity packets, never block-state notifications.
 * Thus the moving parts do not cause repeated chunk-section rebuilds. */
final class PlasticPressSync {
    private PlasticPressSync(){}
    static void send(DistillerStoragePersistence source){
        if(!(source.getLevel() instanceof ServerLevel level))return;
        var packet=source.getUpdatePacket();
        if(packet==null)return;
        var pos=source.getBlockPos();
        var chunk=new ChunkPos(pos.getX()>>4,pos.getZ()>>4);
        for(var player:level.getChunkSource().chunkMap.getPlayers(chunk,false))
            if(player.connection!=null)player.connection.send(packet);
    }
}
