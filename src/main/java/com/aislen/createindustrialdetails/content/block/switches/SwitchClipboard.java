package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.clipboard.ClipboardContent;
import com.simibubi.create.content.equipment.clipboard.ClipboardOverrides.ClipboardType;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID)
public final class SwitchClipboard {
    private static final String KEY = CreateIndustrialDetails.MOD_ID + ":switch";

    private SwitchClipboard() {}

    @SubscribeEvent
    public static void copy(RightClickBlock event) {
        ItemStack clipboard = event.getItemStack();
        Player player = event.getEntity();
        if (!AllBlocks.CLIPBOARD.isIn(clipboard)) return;
        var target = target(player, event.getHitVec());
        if (target == null) return;

        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
        event.setCanceled(true);
        if (player.level().isClientSide) return;

        CompoundTag values = new CompoundTag();
        CompoundTag settings = new CompoundTag();
        settings.putString("Type", target.instance.type.id());
        target.instance.configuration.write(settings, player.registryAccess());
        values.put(KEY, settings);
        clipboard.set(AllDataComponents.CLIPBOARD_CONTENT, content(clipboard)
                .setType(ClipboardType.WRITTEN).setCopiedValues(values));
        feedback(player, target.instance, "clipboard.copied_from");
    }

    @SubscribeEvent
    public static void paste(LeftClickBlock event) {
        if (event.getAction() != LeftClickBlock.Action.START || !canPaste(event.getItemStack())) return;
        Player player = event.getEntity();
        // The native attack packet provides the position and face, so raycast for the precise hit.
        if (!(player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult hit)
                || !hit.getBlockPos().equals(event.getPos())) return;
        var target = target(player, hit);
        if (target == null) return;
        event.setCanceled(true);
        if (player.level().isClientSide) return;

        CompoundTag settings = content(event.getItemStack()).copiedValues().orElseThrow().getCompound(KEY);
        var source = SwitchType.byId(settings.getString("Type"));
        if (source == null || !validOptionalCompound(settings, "Settings")) return;
        var first = readFrequency(settings, "First", player);
        var second = readFrequency(settings, "Second", player);
        var channel = SwitchInstance.Configuration.readChannel(settings);
        if (first == null || second == null || (settings.contains("Channel") && channel == null)) return;

        var specific = target.instance.type.acceptsSettingsFrom(source)
                ? target.instance.type.decodeSettings(settings.getCompound("Settings"))
                : target.instance.configuration.settings();
        target.container.applyConfiguration(target.slot, new SwitchInstance.Configuration(first, second,
                target.container.isConsoleMounted() ? channel : null, specific));
        feedback(player, target.instance, "clipboard.pasted_to");
    }

    public static boolean canCopy(Player player, BlockHitResult hit) {
        return target(player, hit) != null;
    }

    public static boolean canPaste(ItemStack clipboard) {
        return AllBlocks.CLIPBOARD.isIn(clipboard)
                && content(clipboard).copiedValues().filter(values -> values.contains(KEY, Tag.TAG_COMPOUND)).isPresent();
    }

    private static ClipboardContent content(ItemStack clipboard) {
        return clipboard.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY);
    }

    private static @Nullable Target target(Player player, BlockHitResult hit) {
        var level = player.level();
        var pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || player.isSpectator() || player.isShiftKeyDown()
                || !player.mayBuild() || !player.canInteractWithBlock(pos, 1) || !level.mayInteract(player, pos)
                || !(level.getBlockEntity(pos) instanceof SwitchContainerBlockEntity container)) return null;
        int slot = container.target(hit, player);
        var instance = container.instance(slot);
        return instance == null ? null : new Target(container, slot, instance);
    }

    private static @Nullable ItemStack readFrequency(CompoundTag settings, String key, Player player) {
        if (!settings.contains(key)) return ItemStack.EMPTY;
        if (!settings.contains(key, Tag.TAG_COMPOUND)) return null;
        return ItemStack.parse(player.registryAccess(), settings.getCompound(key))
                .map(stack -> stack.copyWithCount(1)).orElse(null);
    }

    private static boolean validOptionalCompound(CompoundTag tag, String key) {
        return !tag.contains(key) || tag.contains(key, Tag.TAG_COMPOUND);
    }

    private static void feedback(Player player, SwitchInstance instance, String key) {
        player.displayClientMessage(CreateLang.translate(key, Component.translatable(instance.type.translationKey())
                .withStyle(ChatFormatting.WHITE)).style(ChatFormatting.GREEN).component(), true);
    }

    private record Target(SwitchContainerBlockEntity container, int slot, SwitchInstance instance) {}
}
