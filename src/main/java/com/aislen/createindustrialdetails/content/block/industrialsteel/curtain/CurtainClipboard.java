package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.equipment.clipboard.ClipboardContent;
import com.simibubi.create.content.equipment.clipboard.ClipboardOverrides.ClipboardType;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.*;

@EventBusSubscriber(modid = CreateIndustrialDetails.MOD_ID)
public final class CurtainClipboard {
    static final String KEY = CreateIndustrialDetails.MOD_ID + ":strip_curtain";

    private CurtainClipboard() {}

    record Configuration(int length, CurtainFlapStyle flap, CurtainRailStyle rail, CurtainArrangement arrangement,
                         int strips, int lengths, int materials, boolean weighted, CurtainCollection direction, boolean analogue) {
        static Configuration of(StripCurtainBlockEntity curtain) {
            var state = curtain.getBlockState();
            var settings = curtain.settings();
            var slide = curtain.slideState();
            return new Configuration(height(state), state.getValue(FLAP_STYLE), state.getValue(RAIL_STYLE), settings.arrangement(),
                    settings.strips(), settings.lengths(), settings.materials(), settings.weighted(), slide.direction(), slide.analogue());
        }

        void write(CompoundTag tag) {
            tag.putInt("Version", 1);
            tag.putInt("Length", length);
            tag.putString("Flap", flap.itemName());
            tag.putString("Rail", rail.id());
            tag.putString("Arrangement", arrangement.id());
            tag.putInt("Strips", strips);
            tag.putInt("StripLengths", lengths);
            tag.putInt("StripMaterials", materials);
            tag.putBoolean("Weighted", weighted);
            tag.putString("Collection", direction.id());
            tag.putBoolean("Analogue", analogue);
        }

        static Configuration read(CompoundTag tag) {
            if (tag.getInt("Version") != 1 || !tag.contains("Strips", Tag.TAG_INT)
                    || !tag.contains("StripLengths", Tag.TAG_INT) || !tag.contains("StripMaterials", Tag.TAG_INT)) return null;
            int length = tag.getInt("Length");
            int strips = tag.getInt("Strips");
            int lengths = tag.getInt("StripLengths");
            int materials = tag.getInt("StripMaterials");
            var flap = CurtainFlapStyle.fromItem(tag.getString("Flap"));
            var rail = CurtainRailStyle.fromId(tag.getString("Rail"));
            var arrangement = CurtainArrangement.fromId(tag.getString("Arrangement"));
            var direction = CurtainCollection.parse(tag.getString("Collection"));
            if (length < 1 || length > MAX_HEIGHT || strips < 0 || strips > ALL_STRIPS
                    || lengths < 0 || lengths >= 1 << (3 * STRIPS) || materials < 0 || materials >= 1 << (4 * STRIPS)
                    || !flap.itemName().equals(tag.getString("Flap")) || !rail.id().equals(tag.getString("Rail"))
                    || !arrangement.id().equals(tag.getString("Arrangement")) || direction == null) return null;
            for (int strip = 0; strip < STRIPS; strip++) {
                if ((lengths >>> (strip * 3) & 7) > length) return null;
                int id = materials >>> (strip * 4) & 15;
                if (id != 0 && CurtainFlapStyle.byPackedId(id) == null) return null;
            }
            return new Configuration(length, flap, rail, arrangement, strips, lengths, materials,
                    tag.getBoolean("Weighted"), direction, tag.getBoolean("Analogue"));
        }
    }

    @SubscribeEvent
    public static void copy(RightClickBlock event) {
        var stack = event.getItemStack();
        if (!AllBlocks.CLIPBOARD.isIn(stack)) return;
        var player = event.getEntity();
        var curtain = target(player, event.getPos());
        if (curtain == null) return;
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
        if (event.getLevel().isClientSide) return;
        var data = new CompoundTag();
        curtain.writeToClipboard(player.registryAccess(), data, event.getFace());
        var content = stack.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY);
        var values = content.copiedValues().map(CompoundTag::copy).orElseGet(CompoundTag::new);
        values.put(KEY, data);
        stack.set(AllDataComponents.CLIPBOARD_CONTENT, content.setType(ClipboardType.WRITTEN).setCopiedValues(values));
        feedback(player, curtain, "clipboard.copied_from");
    }

    @SubscribeEvent
    public static void paste(LeftClickBlock event) {
        if (event.getAction() != LeftClickBlock.Action.START || !AllBlocks.CLIPBOARD.isIn(event.getItemStack())) return;
        var tag = pastedSettings(event.getItemStack());
        if (tag == null) return;
        var player = event.getEntity();
        var curtain = target(player, event.getPos());
        if (curtain == null) return;
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);
        event.setCanceled(true);
        if (event.getLevel().isClientSide) return;
        if (curtain.readFromClipboard(player.registryAccess(), tag, player, event.getFace(), false))
            feedback(player, curtain, "clipboard.pasted_to");
        else player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                "block.create_industrial_details.industrial_strip_curtain.clipboard_obstructed"), true);
    }

    public static boolean canCopy(Player player, BlockHitResult hit) {
        return hit.getType() == HitResult.Type.BLOCK && target(player, hit.getBlockPos()) != null;
    }

    public static boolean canPaste(ItemStack stack) { return pastedSettings(stack) != null; }

    private static CompoundTag pastedSettings(ItemStack stack) {
        return stack.getOrDefault(AllDataComponents.CLIPBOARD_CONTENT, ClipboardContent.EMPTY).copiedValues()
                .filter(tag -> tag.contains(KEY, Tag.TAG_COMPOUND)).map(tag -> tag.getCompound(KEY)).orElse(null);
    }

    private static StripCurtainBlockEntity target(Player player, net.minecraft.core.BlockPos pos) {
        var level = player.level();
        if (player.isSpectator() || player.isShiftKeyDown() || !player.mayBuild()
                || !player.canInteractWithBlock(pos, 1) || !level.mayInteract(player, pos)) return null;
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof IndustrialStripCurtainBlock ? owner(level, pos, state) : null;
    }

    private static void feedback(Player player, StripCurtainBlockEntity curtain, String key) {
        player.displayClientMessage(CreateLang.translate(key, curtain.getBlockState().getBlock().getName())
                .style(net.minecraft.ChatFormatting.GREEN).component(), true);
    }
}
