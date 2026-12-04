package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(WrenchItem.class)
abstract class BeltHoodWrenchMixin {
    @WrapMethod(method = "useOn")
    private InteractionResult cid$creativePickup(UseOnContext context, Operation<InteractionResult> original) {
        var player = context.getPlayer();
        var state = context.getLevel().getBlockState(context.getClickedPos());
        return BeltHoods.withoutRecovery(player != null && player.isCreative() && BeltHoods.supported(state),
                () -> original.call(context));
    }
}
