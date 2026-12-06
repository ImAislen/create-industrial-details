package com.aislen.createindustrialdetails.content.block.paintedsteel;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.variant.SelectItemVariant;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModCreativeTabs;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PaintedSteelGameTests {
    @GameTest(template = "empty")
    public static void paintedSteelCreativeTabShowsOnlyYellowButKeepsAllColoursSearchable(GameTestHelper helper) {
        var level = helper.getLevel();
        var parameters = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess());
        var foundations = ModCreativeTabs.FOUNDATIONS_TAB.get();
        var timber = ModCreativeTabs.TIMBER_TAB.get();
        foundations.buildContents(parameters);
        timber.buildContents(parameters);

        var player = helper.makeMockPlayer(GameType.CREATIVE);
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var families = List.of(ModBlocks.PAINTED_STEELS, ModBlocks.CORRUGATED_PAINTED_STEELS,
                ModBlocks.PAINTED_STEEL_POSTS, ModBlocks.PAINTED_STEEL_RAILINGS);
        for (var family : families) {
            helper.assertTrue(family.size() == 16, "Each Painted Steel family contains all 16 dyes");
            for (var colour : DyeColor.values()) {
                var block = family.get(colour).get();
                var item = block.asItem();
                var itemId = BuiltInRegistries.BLOCK.getKey(block);
                helper.assertTrue(BuiltInRegistries.ITEM.get(itemId) == item,
                        "The item remains registered at " + itemId);
                long shown = foundations.getDisplayItems().stream().filter(stack -> stack.is(item)).count();
                long searchable = foundations.getSearchTabDisplayItems().stream().filter(stack -> stack.is(item)).count();
                helper.assertTrue(shown == (colour == DyeColor.YELLOW ? 1 : 0) && searchable == 1,
                        "Foundations displays yellow and includes each colour exactly once in search");
                helper.assertTrue(timber.getSearchTabDisplayItems().stream().noneMatch(stack -> stack.is(item)),
                        "Painted Steel does not appear in Timber");
                var state = block.defaultBlockState();
                level.setBlockAndUpdate(pos, state);
                helper.assertTrue(state.getCloneItemStack(hit, level, pos, player).is(item),
                        "Pick block returns " + itemId);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void paintedSteelVariantSelectionPlacementAndPickup(GameTestHelper helper) {
        helper.assertTrue(ModBlocks.PAINTED_STEELS.size() == 16, "Every vanilla dye has painted steel");
        for (var paintedSteel : ModBlocks.PAINTED_STEELS.values()) {
            testVariants(helper, paintedSteel.get());
        }
        helper.succeed();
    }

    private static void testVariants(GameTestHelper helper, PaintedSteelBlock block) {
        var level = helper.getLevel();
        var item = (PaintedSteelBlockItem) block.asItem();
        var itemId = BuiltInRegistries.ITEM.getKey(item);
        var stack = new ItemStack(item, 4);
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "painted-steel"),
                ClientInformation.createDefault());
        player.getInventory().setItem(0, stack);

        helper.assertTrue(item.selectedVariant(stack).equals("standard"), "Existing items default to Standard");
        helper.assertTrue(new SelectItemVariant(0, itemId, "standard", "connected").apply(player),
                "The shared variant selection packet selects Connected");
        helper.assertTrue(!new SelectItemVariant(0, itemId, "standard", "connected").apply(player),
                "A stale selection request is rejected");
        var connectedStack = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
        helper.assertTrue(PaintedSteelBlockItem.isConnected(connectedStack) && connectedStack.getCount() == 4,
                "The selected variant and stack count survive saving");
        helper.assertTrue(new SelectItemVariant(0, itemId, "connected", "standard").apply(player)
                        && !stack.has(ModDataComponents.ITEM_VARIANT.get()),
                "Selecting Standard clears the variant component");

        var legacy = new CompoundTag();
        legacy.putString("Name", itemId.toString());
        helper.assertTrue(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), legacy) == block.defaultBlockState(),
                "Existing blocks with no saved property retain the standard appearance");

        var support = helper.absolutePos(new BlockPos(2, 2, 2));
        var pos = support.above();
        var builder = helper.makeMockPlayer(GameType.SURVIVAL);
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        for (ItemStack placing : new ItemStack[]{stack, connectedStack}) {
            boolean connected = PaintedSteelBlockItem.isConnected(placing);
            builder.setItemInHand(InteractionHand.MAIN_HAND, placing);
            var placeHit = new BlockHitResult(Vec3.atCenterOf(support).relative(Direction.UP, .5), Direction.UP, support, false);
            helper.assertTrue(placing.useOn(new UseOnContext(builder, InteractionHand.MAIN_HAND, placeHit)).consumesAction(),
                    "The chosen painted steel variant places normally");
            var state = level.getBlockState(pos);
            helper.assertTrue(state.is(block) && state.getValue(PaintedSteelBlock.CONNECTED) == connected,
                    "The placed state matches the selected item variant");
            var blockHit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, .5), Direction.UP, pos, false);
            helper.assertTrue(PaintedSteelBlockItem.isConnected(block.getCloneItemStack(state, blockHit, level, pos, builder)) == connected,
                    "Pick block preserves the placed variant");
            var drops = Block.getDrops(state, level, pos, null, builder, new ItemStack(Items.IRON_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item)
                            && PaintedSteelBlockItem.isConnected(drops.getFirst()) == connected,
                    "The ordinary loot table returns one item with the placed variant");
            var wrench = AllItems.WRENCH.asStack();
            builder.setShiftKeyDown(true);
            builder.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            int before = countVariant(builder, item, connected);
            helper.assertTrue(wrench.getItem().useOn(new UseOnContext(builder, InteractionHand.MAIN_HAND, blockHit)).consumesAction()
                            && level.isEmptyBlock(pos) && countVariant(builder, item, connected) == before + 1,
                    "Create's wrench returns one item with the placed variant");
            builder.setShiftKeyDown(false);
        }
    }

    private static int countVariant(Player player, PaintedSteelBlockItem item, boolean connected) {
        return player.getInventory().items.stream().filter(stack -> stack.is(item)
                        && PaintedSteelBlockItem.isConnected(stack) == connected)
                .mapToInt(ItemStack::getCount).sum();
    }
}
