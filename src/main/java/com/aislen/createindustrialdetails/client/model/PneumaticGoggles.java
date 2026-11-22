package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.pneumatic.*;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class PneumaticGoggles {
    private static final String PREFIX = "create_industrial_details.pneumatic.goggles.";
    private static BlockPos target;
    private static Object level;
    private static CompoundTag snapshot;
    private static int cooldown;

    private PneumaticGoggles() {}

    private static BlockPos aimed(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.player.isSpectator() || mc.options.hideGui
                || !GogglesItem.isWearingGoggles(mc.player) || !(mc.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return null;
        var state = mc.level.getBlockState(hit.getBlockPos());
        return state.getBlock() instanceof PneumaticStationBlock ? PneumaticStationBlock.base(state, hit.getBlockPos()) : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        var pos = aimed(mc);
        if (mc.level != level || !java.util.Objects.equals(target, pos)) {
            level = mc.level;
            target = pos;
            snapshot = null;
        }
        if (cooldown > 0) cooldown--;
        if (target != null && cooldown == 0) {
            cooldown = 10;
            PacketDistributor.sendToServer(new PneumaticEvents.DiagnosticRequest(target, snapshot != null));
        }
    }

    static void receive(CompoundTag data) {
        if (target != null && target.asLong() == data.getLong("Pos")) snapshot = data;
    }

    public static void append(List<Component> lines) {
        var mc = Minecraft.getInstance();
        if (snapshot == null || target == null || !target.equals(aimed(mc)) || mc.level != level) return;
        var data = snapshot;
        var state = mc.level.getBlockState(target);
        if (!(state.getBlock() instanceof PneumaticStationBlock station) || !station.kind.name().equals(data.getString("Kind"))) return;
        CreateLang.builder().add(state.getBlock().getName()).forGoggles(lines);
        switch (station.kind) {
            case LAUNCHER -> {
                line(lines, "rpm", String.format(Locale.ROOT, "%.1f", data.getFloat("RPM")));
                status(lines, data);
                if (data.contains("Length")) line(lines, "length", String.format(Locale.ROOT, "%.1f", data.getDouble("Length")));
                if (data.contains("Boosters")) line(lines, "boosters", data.getInt("Boosters"));
                if (data.contains("EmptyBoosterDistance"))
                    line(lines, "empty_booster_distance", String.format(Locale.ROOT, "%.1f", data.getDouble("EmptyBoosterDistance")));
                line(lines, "fuel", data.getInt("Fuel"));
                line(lines, data.getBoolean("Connected") ? "destination_connected" : "destination_missing");
            }
            case BOOSTER -> {
                line(lines, "fuel", data.getInt("Fuel"));
                status(lines, data);
                line(lines, "range", (int) PneumaticNetwork.IMPULSE_RANGE);
            }
            case RECEIVER -> {
                line(lines, "packages", data.getInt("Packages"));
                line(lines, "capacity", data.getInt("Capacity"));
                line(lines, "reserved", data.getInt("Reserved"));
                if (data.getInt("Loose") > 0) line(lines, "loose", data.getInt("Loose"));
            }
            case SUPPORT -> line(lines, "spans", data.getInt("Spans"));
        }
    }

    private static void status(List<Component> lines, CompoundTag data) {
        String key = data.getString("Status").toLowerCase(Locale.ROOT);
        line(lines, "status", Component.translatable(PREFIX + (key.equals("range") ? "range_failure" : key)));
    }

    private static void line(List<Component> lines, String key, Object... args) {
        CreateLang.builder().add(Component.translatable(PREFIX + key, args)).forGoggles(lines, 1);
    }
}
