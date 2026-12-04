package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.belt.BeltSlicer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BeltSlicer.class)
abstract class BeltHoodSlicerMixin {
    @WrapMethod(method = "useWrench")
    private static ItemInteractionResult cid$creativeShortening(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit, BeltSlicer.Feedback feedback, Operation<ItemInteractionResult> original) {
        return BeltHoods.withoutRecovery(player.isCreative(), () -> original.call(state, level, pos, player, hand, hit, feedback));
    }
}
