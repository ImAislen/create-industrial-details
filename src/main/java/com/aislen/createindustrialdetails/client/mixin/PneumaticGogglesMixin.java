package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.client.model.PneumaticGoggles;
import com.simibubi.create.content.equipment.goggles.GoggleOverlayRenderer;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(value = GoggleOverlayRenderer.class, remap = false)
abstract class PneumaticGogglesMixin {
    @ModifyVariable(method = "renderOverlay", at = @At("STORE"), ordinal = 0)
    private static List<Component> addPneumaticInformation(List<Component> tooltip) {
        PneumaticGoggles.append(tooltip);
        return tooltip;
    }
}
