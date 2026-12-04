package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoods;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeltRenderer.class)
abstract class BeltHoodItemRenderingMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void cid$hideItemUnderRoof(BeltBlockEntity belt, float partialTicks, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, Direction facing, Vec3i direction, BeltSlope slope, int verticality,
            boolean alongX, boolean contraption, TransportedItemStack item, Vec3 start, CallbackInfo ci) {
        if (contraption || belt.getLevel() == null) return;
        float offset = belt.getSpeed() == 0 ? item.beltPosition : Mth.lerp(partialTicks, item.prevBeltPosition, item.beltPosition);
        int segment = Mth.floor(offset);
        if (segment < 0 || segment >= belt.beltLength) return;
        int dy = slope == BeltSlope.UPWARD ? segment : slope == BeltSlope.DOWNWARD ? -segment : 0;
        if (BeltHoods.height(belt.getLevel(), belt.getBlockPos().relative(facing, segment).above(dy)) == 1) ci.cancel();
    }
}
