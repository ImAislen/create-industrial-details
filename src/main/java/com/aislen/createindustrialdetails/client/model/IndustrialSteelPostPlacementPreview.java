package com.aislen.createindustrialdetails.client.model;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelPostBlock;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID, value = Dist.CLIENT)
public final class IndustrialSteelPostPlacementPreview {
    private static final String OUTLINE = "industrial_steel_post_preview_";

    private IndustrialSteelPostPlacementPreview() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Pre event) {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        var player = minecraft.player;
        if (minecraft.isPaused() || level == null || player == null || player.isSpectator()
                || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        for (var hand : InteractionHand.values()) {
            var stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof IndustrialSteelPostBlock post)) continue;
            var targeted = level.getBlockState(hit.getBlockPos());
            if (targeted.getBlock() instanceof IndustrialSteelPostBlock && !player.isSecondaryUseActive()) return;
            if (targeted.getBlock() instanceof IndustrialSteelSheetBlock
                    && IndustrialSteelPostBlock.assistedPlacement(player, level, targeted, hit.getBlockPos(), hit, stack).isSuccessful())
                return;
            var context = new BlockPlaceContext(new UseOnContext(player, hand, hit));
            var pos = context.getClickedPos();
            if (!context.canPlace() || !level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !player.mayUseItemAt(pos, hit.getDirection(), stack)) return;
            var state = post.getStateForPlacement(context);
            var collision = CollisionContext.of(player);
            if (!level.isUnobstructed(state, pos, collision)) return;
            var boxes = state.getShape(level, pos, collision).toAabbs();
            var outliner = Outliner.getInstance();
            for (int i = 0; i < boxes.size(); i++) {
                outliner.showAABB(OUTLINE + i, boxes.get(i).move(pos).inflate(1 / 1024.0))
                        .colored(0x73CCA6).lineWidth(1 / 32f);
            }
            return;
        }
    }
}
