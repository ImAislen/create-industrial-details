package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelSheetPostConnections;
import com.aislen.createindustrialdetails.content.block.industrialsteel.SteelRailingGeometry;
import com.aislen.createindustrialdetails.client.model.CurtainClientConnections;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
abstract class ClientSteelPostShapeMixin {
    // Packet-applied changes skip block removal and neighbour shape callbacks on the client.
    @Inject(method = "setBlocksDirty", at = @At("HEAD"))
    private void cid$invalidatePostShapes(BlockPos pos, BlockState before, BlockState after, CallbackInfo ci) {
        var level = (ClientLevel) (Object) this;
        SteelSheetPostConnections.sheetChanged(level, pos, before, after);
        SteelRailingGeometry.changed(level, pos, before, after);
        if (before != after && (before.getBlock() instanceof IndustrialStripCurtainBlock
                || after.getBlock() instanceof IndustrialStripCurtainBlock)) CurtainClientConnections.changed(level, pos);
    }
}
