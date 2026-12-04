package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ServerPlayerGameMode.class)
abstract class BeltHoodCreativeBreakMixin {
    @Shadow public abstract boolean isCreative();

    @WrapMethod(method = "removeBlock")
    private boolean cid$creativeBeltRemoval(BlockPos pos, BlockState state, boolean canHarvest, Operation<Boolean> original) {
        return BeltHoods.withoutRecovery(isCreative() && BeltHoods.supported(state), () -> original.call(pos, state, canHarvest));
    }
}
