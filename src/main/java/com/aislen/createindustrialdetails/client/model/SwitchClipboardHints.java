package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.switches.SwitchClipboard;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.CurtainClipboard;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.ArrayList;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class SwitchClipboardHints {
    private SwitchClipboardHints() {}

    @SubscribeEvent
    public static void showTooltip(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)) return;
        var clipboard = mc.player.getMainHandItem();
        if (!AllBlocks.CLIPBOARD.isIn(clipboard)) return;
        boolean curtain = CurtainClipboard.canCopy(mc.player, hit);
        if (!curtain && !SwitchClipboard.canCopy(mc.player, hit)) return;
        var lines = new ArrayList<MutableComponent>();
        lines.add(CreateLang.translateDirect("clipboard.actions"));
        lines.add(CreateLang.translateDirect("clipboard.to_copy", Component.keybind("key.use")));
        if (curtain ? CurtainClipboard.canPaste(clipboard) : SwitchClipboard.canPaste(clipboard)) {
            lines.add(CreateLang.translateDirect("clipboard.to_paste", Component.keybind("key.attack")));
        }
        CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(lines);
    }
}
