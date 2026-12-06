package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.content.block.conveyor.BeltHoodAccess;
import com.aislen.createindustrialdetails.content.block.conveyor.HoodMaterial;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BeltRenderer.class)
abstract class BeltHoodItemRenderingMixin {
    @WrapMethod(method = "renderItem")
    private void cid$renderItemUnderHood(BeltBlockEntity belt, float partialTicks, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, Direction facing, Vec3i direction, BeltSlope slope, int verticality,
            boolean alongX, boolean contraption, TransportedItemStack item, Vec3 start, Operation<Void> original) {
        boolean fit = false;
        float offset = 0;
        boolean isPackage = false;
        if (!contraption && belt.getLevel() != null
                && (slope == BeltSlope.HORIZONTAL || slope == BeltSlope.UPWARD || slope == BeltSlope.DOWNWARD)) {
            offset = belt.getSpeed() == 0 ? item.beltPosition : Mth.lerp(partialTicks, item.prevBeltPosition, item.beltPosition);
            int segment = Mth.floor(offset);
            var hood = cid$standardHood(belt, direction, verticality, segment);
            if (hood != null && hood != HoodMaterial.PERFORATED_INDUSTRIAL_STEEL) return;

            isPackage = PackageItem.isPackage(item.stack);
            // Fit the whole model before its leading edge enters the hood and until its trailing edge clears it.
            float reach = isPackage ? .875f : .5f;
            float positionInSegment = offset - segment;
            fit = hood == HoodMaterial.PERFORATED_INDUSTRIAL_STEEL
                    || (positionInSegment < reach && cid$standardHood(belt, direction, verticality, segment - 1) == HoodMaterial.PERFORATED_INDUSTRIAL_STEEL)
                    || (positionInSegment > 1 - reach && cid$standardHood(belt, direction, verticality, segment + 1) == HoodMaterial.PERFORATED_INDUSTRIAL_STEEL);
        }

        if (!fit) {
            original.call(belt, partialTicks, pose, buffers, light, overlay, facing, direction, slope, verticality,
                    alongX, contraption, item, start);
            return;
        }

        pose.pushPose();
        try {
            cid$fitUnderRoof(pose, facing, direction, verticality, offset, belt.beltLength, isPackage);
            original.call(belt, partialTicks, pose, buffers, light, overlay, facing, direction, slope, verticality,
                    alongX, contraption, item, start);
        } finally {
            pose.popPose();
        }
    }

    private static HoodMaterial cid$standardHood(BeltBlockEntity belt, Vec3i direction, int verticality, int segment) {
        if (segment < 0 || segment >= belt.beltLength) return null;
        BlockPos pos = belt.getBlockPos().offset(direction.getX() * segment, verticality * segment, direction.getZ() * segment);
        return belt.getLevel().getBlockEntity(pos) instanceof BeltHoodAccess hood && hood.cidHoodHeight() == 1
                ? hood.cidHoodMaterial() : null;
    }

    private static void cid$fitUnderRoof(PoseStack pose, Direction facing, Vec3i direction, int verticality,
            float offset, int length, boolean isPackage) {
        // Match Create's moving item pivot. The belt surface is at pixel 13 and the roof begins at pixel 15.
        float slopePosition = Mth.clamp(offset, .5f, length - .5f);
        float slopeAngle = offset == slopePosition ? 45 * verticality : 0;
        float x = direction.getX() * offset;
        float y = verticality * (slopePosition - .5f);
        float z = direction.getZ() * offset;
        Axis slopeAxis = Axis.of(facing.getClockWise().step());
        float normalOffset = slopeAngle == 0 ? -1.25f / 16 : (5.75f - 7 / Mth.SQRT_OF_TWO) / 16;
        float width = isPackage ? .45f : .75f;

        pose.translate(x, y, z);
        if (slopeAngle != 0) pose.mulPose(slopeAxis.rotationDegrees(slopeAngle));
        pose.translate(0, normalOffset, 0);
        pose.scale(width, .1f, width);
        if (slopeAngle != 0) pose.mulPose(slopeAxis.rotationDegrees(-slopeAngle));
        pose.translate(-x, -y, -z);
    }
}
