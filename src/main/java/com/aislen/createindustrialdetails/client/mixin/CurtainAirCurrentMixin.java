package com.aislen.createindustrialdetails.client.mixin;

import com.aislen.createindustrialdetails.client.model.CurtainAirflow;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = AirCurrent.class, remap = false)
abstract class CurtainAirCurrentMixin {
    @Unique
    private Map<StripCurtainBlockEntity, CurtainAirflow.Influence> cid$curtains = Map.of();

    // Create rebuilds the synchronized current on clients. This hook reads its finished
    // obstruction-limited range, without scheduling any extra fan or curtain ticks.
    @Inject(method = "rebuild", at = @At("TAIL"))
    private void cid$updateCurtains(CallbackInfo ci) {
        var current = (AirCurrent) (Object) this;
        var targets = CurtainAirflow.targets(current);
        cid$curtains.forEach((curtain, influence) -> {
            if (!targets.containsKey(curtain)) curtain.airflowChanged(current, 0, 1, 0);
        });
        targets.forEach((curtain, influence) -> {
            if (!influence.equals(cid$curtains.get(curtain)))
                curtain.airflowChanged(current, influence.strength(), influence.minimumLength(), influence.column());
        });
        cid$curtains = targets;
    }
}
