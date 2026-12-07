package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class CurtainBundleHighlight {
    private CurtainBundleHighlight() {}

    @SubscribeEvent
    public static void highlight(RenderHighlightEvent.Block event) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var bounds = IndustrialStripCurtainBlock.slidingSelectionOutline(level, event.getTarget());
        if (bounds == null) return;

        // The block retains its individual strip shapes for raycasts and wrench interactions.
        event.setCanceled(true);
        var camera = event.getCamera().getPosition();
        LevelRenderer.renderLineBox(event.getPoseStack(), event.getMultiBufferSource().getBuffer(RenderType.lines()),
                bounds.move(-camera.x, -camera.y, -camera.z), 0, 0, 0, .4f);
    }
}
