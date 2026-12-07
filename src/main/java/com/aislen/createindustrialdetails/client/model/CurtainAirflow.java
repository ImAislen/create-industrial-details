package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.StripCurtainBlockEntity;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.SlidingRailAssembly;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.util.Mth;
import net.minecraft.core.Direction;

import java.util.HashMap;
import java.util.Map;

public final class CurtainAirflow {
    private CurtainAirflow() {}

    public record Influence(float strength, int minimumLength, int column) {}

    public static Map<StripCurtainBlockEntity, Influence> targets(AirCurrent current) {
        var world = current.source.getAirCurrentWorld();
        var direction = current.direction;
        if (world == null || !world.isClientSide || direction == null
                || direction.getAxis().isVertical() || current.maxDistance < .25f) return Map.of();

        Map<StripCurtainBlockEntity, Influence> targets = null;
        var origin = current.source.getAirCurrentPos();
        var flow = current.pushing ? direction : direction.getOpposite();
        var speed = Math.min(1, Math.abs(current.source.getSpeed()) / 128);
        for (int step = 1; step <= Mth.ceil(current.maxDistance); step++) {
            var pos = origin.relative(direction, step);
            var chunk = world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) break;
            var state = chunk.getBlockState(pos);
            if (!(state.getBlock() instanceof IndustrialStripCurtainBlock)
                    || IndustrialStripCurtainBlock.axis(state) != direction.getAxis()) continue;
            double plane = IndustrialStripCurtainBlock.plane(state);
            double distance = step - 1 + (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? plane : 1 - plane);
            if (distance >= current.maxDistance) continue;
            var curtain = IndustrialStripCurtainBlock.owner(world, pos, state);
            if (curtain == null) continue;
            float strength = speed * (1 - .6f * (float) distance / current.maxDistance);
            if (targets == null) targets = new HashMap<>();
            var influence = new Influence(-flow.getAxisDirection().getStep() * strength,
                    curtain.getBlockPos().getY() - pos.getY() + 1, curtain.assemblyIndex());
            if (curtain.assemblyWidth() == 1) targets.put(curtain, influence);
            else for (int i = 0; i < curtain.assemblyWidth(); i++) {
                var member = SlidingRailAssembly.member(world, curtain, i);
                if (member != null) targets.put(member, influence);
            }
        }
        return targets == null ? Map.of() : targets;
    }

}
