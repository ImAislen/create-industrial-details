package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class CurtainClientConnections {
    private CurtainClientConnections() {}

    public static void changed(ClientLevel level, BlockPos pos) {
        invalidate(level, pos);
        for (var side : Direction.Plane.HORIZONTAL) invalidate(level, pos.relative(side));
    }

    private static void invalidate(ClientLevel level, BlockPos pos) {
        var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null && chunk.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain) curtain.invalidateWarningEdges();
    }

    @SubscribeEvent
    public static void chunkLoaded(ChunkEvent.Load event) {
        invalidateAcrossBorder(event);
    }

    @SubscribeEvent
    public static void chunkUnloaded(ChunkEvent.Unload event) {
        invalidateAcrossBorder(event);
    }

    private static void invalidateAcrossBorder(ChunkEvent event) {
        if (!(event.getLevel() instanceof ClientLevel level)) return;
        var pos = event.getChunk().getPos();
        for (var side : Direction.Plane.HORIZONTAL) {
            var chunk = level.getChunkSource().getChunkNow(pos.x + side.getStepX(), pos.z + side.getStepZ());
            if (chunk == null) continue;
            for (var entity : chunk.getBlockEntities().values()) {
                if (!(entity instanceof StripCurtainBlockEntity curtain)) continue;
                var peer = curtain.getBlockPos().relative(side.getOpposite());
                if (pos.x == peer.getX() >> 4 && pos.z == peer.getZ() >> 4) curtain.invalidateWarningEdges();
            }
        }
    }
}
