package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.variant.SelectItemVariant;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.UUID;
import com.aislen.createindustrialdetails.content.block.industrialsteel.IndustrialSteelSheetBlock;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModBlockEntities;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.*;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IndustrialStripCurtainGameTests {
    @GameTest(template = "empty")
    public static void curtainPlacesOneSectionAndAlignsVerticalStacks(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (var axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            player.setYRot(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).toYRot());
            for (int pixel : new int[]{0, 8, 15}) {
                level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                level.setBlockAndUpdate(pos.above(), Blocks.STONE.defaultBlockState());
                var stack = new ItemStack(curtain, 2);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                var point = Vec3.atLowerCornerOf(pos).add(axis == Direction.Axis.X ? (pixel + .5) / 16 : .5,
                        0, axis == Direction.Axis.Z ? (pixel + .5) / 16 : .5);
                helper.assertTrue(use(player, pos.below(), point, Direction.UP) && stack.getCount() == 1,
                        "A curtain uses one item and fits even with a solid block directly overhead");
                var single = level.getBlockState(pos);
                helper.assertTrue(single.is(curtain) && height(single) == 1 && axis(single) == axis && offset(single) == pixel,
                        "The single section keeps the selected orientation and offset");
                level.removeBlock(pos.below(), false);
                helper.assertTrue(level.getBlockState(pos).is(curtain), "A curtain can hang in mid-air");
                level.removeBlock(pos.above(), false);
                player.setYRot(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).getClockWise().toYRot());
                helper.assertTrue(use(player, pos, Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP) && stack.isEmpty(),
                        "Stacking directly on the rail snaps to the same plane even with a different player facing");
                assertColumn(helper, pos, 2);

                var wrench = AllItems.WRENCH.asStack();
                player.setShiftKeyDown(true);
                player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
                var target = axis == Direction.Axis.X ? pos : pos.above();
                var targetHit = new BlockHitResult(Vec3.atCenterOf(target), Direction.NORTH, target, false);
                helper.assertTrue(level.getBlockState(target).getCloneItemStack(targetHit, level, target, player).is(curtain.asItem()),
                        "Pick-block returns the curtain item from either section");
                int before = player.getInventory().countItem(curtain.asItem());
                helper.assertTrue(use(player, target, targetHit.getLocation(), Direction.NORTH)
                                && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above())
                                && player.getInventory().countItem(curtain.asItem()) == before + 2,
                        "Shift-wrenching either section returns both paid sections");
                player.setShiftKeyDown(false);
                player.setYRot(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE).toYRot());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curtainStacksToFiveAndSplitsOrRejoins(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 20, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var stack = new ItemStack(curtain, MAX_HEIGHT + 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        for (int i = 0; i < MAX_HEIGHT; i++) {
            var hit = pos.above(i - 1);
            helper.assertTrue(use(player, hit, Vec3.atCenterOf(hit).add(0, .5, 0), Direction.UP), "A valid stack accepts another section");
            assertColumn(helper, pos, i + 1);
        }
        var top = pos.above(MAX_HEIGHT - 1);
        helper.assertTrue(level.isEmptyBlock(top.above()), "The attempted sixth section has clear placement space");
        boolean added = use(player, top, Vec3.atCenterOf(top).add(0, .5, 0), Direction.UP);
        helper.assertTrue(!added && stack.getCount() == 2 && level.isEmptyBlock(top.above()),
                "A seventh section is rejected without consuming an item. Added " + added + ", stack "
                        + stack.getCount() + ", above " + level.getBlockState(top.above()));
        helper.assertTrue(!use(player, pos, Vec3.atCenterOf(pos).add(0, -.5, 0), Direction.DOWN) && stack.getCount() == 2,
                "The count remains unchanged when the space underneath is blocked");
        var middle = pos.above(2);
        level.destroyBlock(middle, true);
        assertColumn(helper, pos, 2);
        assertColumn(helper, pos.above(3), MAX_HEIGHT - 3);
        helper.assertTrue(use(player, middle.below(), Vec3.atCenterOf(middle.below()).add(0, .5, 0), Direction.UP),
                "Replacing the missing section joins both runs");
        assertColumn(helper, pos, MAX_HEIGHT);
        level.removeBlock(pos.below(), false);
        helper.assertTrue(!use(player, pos, Vec3.atCenterOf(pos).add(0, -.5, 0), Direction.DOWN) && stack.getCount() == 1
                        && level.isEmptyBlock(pos.below()),
                "A seventh section is also rejected when added underneath");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(middle).inflate(1));
        helper.assertTrue(drops.stream().filter(drop -> drop.getItem().is(curtain.asItem()))
                        .mapToInt(drop -> drop.getItem().getCount()).sum() == 1,
                "Only the broken middle section drops an item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curtainRailConnectionsWaterAndLegacyStates(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var lower = readLegacyHalf(helper, "lower");
        var upper = readLegacyHalf(helper, "upper");
        helper.assertTrue(lower.getValue(FLAP_STYLE) == CurtainFlapStyle.CLEAR
                        && upper.getValue(FLAP_STYLE) == CurtainFlapStyle.CLEAR
                        && upper.getValue(RAIL_STYLE) == CurtainRailStyle.GALVANIZED,
                "The original boolean palette entries still select the clear curtain and galvanized rail");
        level.setBlockAndUpdate(pos, lower);
        level.setBlockAndUpdate(pos.above(), upper);
        assertColumn(helper, pos, 2);
        helper.assertTrue(upper.skipRendering(upper, Direction.EAST) && upper.skipRendering(upper, Direction.WEST)
                        && !upper.skipRendering(upper, Direction.NORTH)
                        && !upper.skipRendering(upper.cycle(IndustrialSteelSheetBlock.POSITION), Direction.EAST),
                "Only the ends of coplanar mounting rails are culled");
        helper.assertTrue(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), NbtUtils.writeBlockState(lower)) == lower
                        && NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), NbtUtils.writeBlockState(upper)) == upper,
                "The legacy two-section states retain their layout and waterlogging");
        var bucket = curtain.pickupBlock(null, level, pos.above(), upper);
        helper.assertTrue(bucket.is(Items.WATER_BUCKET) && !level.getFluidState(pos.above()).is(Fluids.WATER)
                        && level.getFluidState(pos).is(Fluids.WATER), "Each section can be drained independently");
        helper.assertTrue(curtain.placeLiquid(level, pos.above(), level.getBlockState(pos.above()), Fluids.WATER.getSource(false)),
                "The upper section can be filled again with a bucket");
        level.destroyBlock(pos.above(), true);
        helper.assertTrue(level.getBlockState(pos.above()).is(Blocks.WATER) && level.getFluidState(pos).is(Fluids.WATER),
                "Breaking a waterlogged section preserves its water and its neighbour");
        assertColumn(helper, pos, 1);
        helper.assertTrue(curtain.getStateDefinition().getPossibleStates().size() == 18_432,
                "The palette expands only for flap and rail styles; lengths, masks, arrangements and active states stay in the block entity");
        helper.succeed();
    }

    private static BlockState readLegacyHalf(GameTestHelper helper, String name) {
        var tag = new CompoundTag();
        tag.putString("Name", "create_industrial_details:industrial_strip_curtain");
        var properties = new CompoundTag();
        properties.putString("half", name);
        properties.putString("axis", "z");
        properties.putString("position", "center");
        properties.putString("translucent", "true");
        properties.putString("galvanized", "true");
        properties.putString("waterlogged", "true");
        tag.put("Properties", properties);
        return NbtUtils.readBlockState(helper.getLevel().holderLookup(Registries.BLOCK), tag);
    }

    private static void assertColumn(GameTestHelper helper, BlockPos bottom, int count) {
        var level = helper.getLevel();
        for (int i = 0; i < count; i++) {
            var pos = bottom.above(i);
            var state = level.getBlockState(pos);
            boolean top = i == count - 1;
            helper.assertTrue(state.is(ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get()) && height(state) == (top ? count : 0),
                    "Only the top section of an aligned run holds the full height");
            helper.assertTrue((level.getBlockEntity(pos) instanceof StripCurtainBlockEntity) == top
                            && ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get().getTicker(level, state, ModBlockEntities.STRIP_CURTAIN.get()) == null,
                    "The run has one animation owner and no block entity ticker");
            var collision = state.getCollisionShape(level, pos);
            var owner = owner(level, pos, state);
            boolean selectable = top || owner != null && owner.strips() != 0;
            helper.assertTrue((top ? collision.min(Direction.Axis.Y) == 15 / 16.0 : collision.isEmpty())
                            && state.getShape(level, pos).isEmpty() != selectable && state.isPathfindable(PathComputationType.LAND),
                    "Only the rail collides and only present geometry is selectable");
        }
    }

    private static boolean use(net.minecraft.world.entity.player.Player player, BlockPos pos, Vec3 point, Direction face) {
        var hit = new BlockHitResult(point, face, pos, false);
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
    }

    @GameTest(template = "empty")
    public static void curtainPlacementHelperAndTranslucentVariant(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 20, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var source = curtain.defaultBlockState().setValue(IndustrialSteelSheetBlock.POSITION,
                IndustrialSteelSheetBlock.Position.PIXEL_4);
        level.setBlockAndUpdate(pos, source);
        level.setBlockAndUpdate(pos.east(), source);
        level.setBlockAndUpdate(pos.east(2), Blocks.WATER.defaultBlockState());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var item = (StripCurtainItem) curtain.asItem();
        var stack = new ItemStack(item, 2);
        helper.assertTrue(item.selectVariant(stack, "translucent") && StripCurtainItem.isTranslucent(stack),
                "The existing Alt-menu component selects the semi-transparent item");
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.EAST, .5), Direction.EAST, pos, false);
        var offset = assistedPlacement(player, level, source, pos, hit, stack);
        helper.assertTrue(offset.isSuccessful() && offset.getBlockPos().equals(pos.east(2))
                        && offset.getTransform().apply(source).getValue(FLAP_STYLE) == CurtainFlapStyle.CLEAR,
                "Create skips the aligned run and previews the held finish at the first open cell");
        helper.assertTrue(source.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                        && stack.getCount() == 1, "Create's assisted placement consumes one curtain");
        var translucent = level.getBlockState(pos.east(2));
        helper.assertTrue(translucent.getValue(FLAP_STYLE) == CurtainFlapStyle.CLEAR && translucent.getFluidState().isSourceOfType(Fluids.WATER)
                        && offset(translucent) == 4 && axis(translucent) == axis(source)
                        && translucent.skipRendering(source, Direction.WEST),
                "Assisted placement keeps the depth and waterlogging, and the rail joins either finish");
        var translucentHit = new BlockHitResult(Vec3.atCenterOf(pos.east(2)).add(0, .5, 0),
                Direction.UP, pos.east(2), false);
        helper.assertTrue(StripCurtainItem.isTranslucent(translucent.getCloneItemStack(
                translucentHit, level, pos.east(2), player)), "Pick-block preserves the selected finish");
        helper.assertTrue(translucent.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, translucentHit).consumesAction()
                        && stack.isEmpty(), "Vertical assistance extends the same variant");
        assertColumn(helper, pos.east(2), 2);
        var recovered = net.minecraft.world.level.block.Block.getDrops(translucent, level, pos.east(2),
                null, player, new ItemStack(Items.IRON_PICKAXE));
        helper.assertTrue(recovered.size() == 1 && StripCurtainItem.isTranslucent(recovered.getFirst()),
                "Loot retains the finish of the removed curtain");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        player.setShiftKeyDown(true);
        helper.assertTrue(!assistedPlacement(player, level, source, pos, hit, player.getMainHandItem()).isSuccessful(),
                "Sneaking bypasses the helper");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curtainMovementIsDirectionalSelectiveAndThrottled(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 3, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        for (int i = 0; i < MAX_HEIGHT; i++) {
            var section = pos.above(i);
            level.setBlockAndUpdate(section, curtain.defaultBlockState());
            curtain.setPlacedBy(level, section, level.getBlockState(section), null, ItemStack.EMPTY);
        }
        var lower = level.getBlockState(pos);
        var entity = (StripCurtainBlockEntity) level.getBlockEntity(pos.above(MAX_HEIGHT - 1));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var mob = EntityType.COW.create(level);
        var item = new ItemEntity(level, 0, 0, 0, new ItemStack(Items.IRON_NUGGET));
        for (var axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            var state = lower.setValue(BlockStateProperties.HORIZONTAL_AXIS, axis);
            for (boolean positive : new boolean[]{false, true}) {
                int playerImpulse = sample(state, pos, player, .54, positive);
                int mobImpulse = sample(state, pos, mob, .54, positive);
                int itemImpulse = sample(state, pos, item, .13, positive);
                helper.assertTrue(playerImpulse != 0 && ((playerImpulse & 16) != 0) == positive
                                && ((mobImpulse & 16) != 0) == positive && Integer.bitCount(mobImpulse & 15) >= 3,
                        "Players and large mobs send a flap impulse in either direction along both axes");
                helper.assertTrue(Integer.bitCount(itemImpulse & 15) == 1 && (itemImpulse >>> 5) < (mobImpulse >>> 5),
                        "A small dropped item affects only one strip with less force");
                player.xo = player.getX();
                player.zo = player.getZ();
                helper.assertTrue(crossingImpulse(state, pos, player) == 0,
                        "A stationary entity overlapping the curtain sends no impulse");
            }
        }
        sample(lower, pos, player, .54, true);
        lower.entityInside(level, pos, player);
        level.getBlockState(pos.above()).entityInside(level, pos.above(), player);
        helper.assertTrue(!entity.queueContact(), "Callbacks from both halves share one block event cooldown");
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(entity.queueContact(), "The curtain can accept another crossing after the cooldown");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainConfigurationPagesAreIndependent(GameTestHelper helper) {
        var level = helper.getLevel();
        var item = (StripCurtainItem) ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get().asItem();
        var id = BuiltInRegistries.ITEM.getKey(item);
        var player = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "curtain-pages"),
                ClientInformation.createDefault());
        var stack = new ItemStack(item);
        player.getInventory().setItem(0, stack);
        helper.assertTrue(item.pages().size() == 4 && item.pages().getFirst().options().size() == 9
                        && item.pages().get(1).options().size() == 4 && item.pages().get(2).options().size() == 3
                        && item.pages().get(3).options().size() == 2
                        && item.selectedVariant(stack, item.pages().get(2)).equals("standard"),
                "All four pages expose their choices and old stacks default to Standard");
        helper.assertTrue(!new SelectItemVariant(0, id, "unknown", "industrial", "galvanized").apply(player)
                        && !new SelectItemVariant(0, id, "rail", "industrial", "amber").apply(player),
                "Unknown pages and invalid cross-page values are rejected on the server");
        var pos = helper.absolutePos(new BlockPos(2, 20, 2));
        for (var style : CurtainFlapStyle.values()) {
            helper.assertTrue(new SelectItemVariant(0, id, "", item.selectedVariant(stack), style.itemName()).apply(player),
                    "Each flap style can be selected independently");
            for (var rail : CurtainRailStyle.values()) {
                helper.assertTrue(new SelectItemVariant(0, id, "rail", item.selectedVariant(stack, item.pages().get(1)), rail.id()).apply(player),
                        "Each rail style can be selected independently");
                for (var arrangement : CurtainArrangement.values()) {
                    helper.assertTrue(new SelectItemVariant(0, id, "arrangement", item.selectedVariant(stack, item.pages().get(2)),
                            arrangement.id()).apply(player), "Each arrangement can be selected independently");
                    boolean weighted = (style.ordinal() + arrangement.ordinal()) % 2 == 0;
                    helper.assertTrue(new SelectItemVariant(0, id, "weight", item.selectedVariant(stack, item.pages().get(3)),
                            weighted ? "weighted" : "standard").apply(player), "Weight is selected independently");
                    var saved = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
                    helper.assertTrue(StripCurtainItem.flap(saved) == style && StripCurtainItem.rail(saved) == rail
                                    && StripCurtainItem.arrangement(saved) == arrangement && StripCurtainItem.weighted(saved) == weighted,
                            "All four choices survive independent server changes and item serialization");
                    level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                    var builder = helper.makeMockPlayer(GameType.CREATIVE);
                    builder.setItemInHand(InteractionHand.MAIN_HAND, saved);
                    helper.assertTrue(use(builder, pos.below(), Vec3.atBottomCenterOf(pos), Direction.UP),
                            "Each finish and arrangement combination can be placed");
                    var state = level.getBlockState(pos);
                    helper.assertTrue(state.getValue(FLAP_STYLE) == style && state.getValue(RAIL_STYLE) == rail
                                    && owner(level, pos, state).arrangement() == arrangement
                                    && owner(level, pos, state).weighted() == weighted,
                            "The placed block preserves every selected option");
                    level.removeBlock(pos, false);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainAdjustsLengthAndRestoresIndividualStrips(GameTestHelper helper) {
        var level = helper.getLevel();
        var top = helper.absolutePos(new BlockPos(2, 25, 2));
        var curtain = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var wrench = AllItems.WRENCH.asStack();
        for (var direction : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            level.setBlockAndUpdate(top, curtain.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, direction)
                    .setValue(FLAP_STYLE, CurtainFlapStyle.BLUE).setValue(RAIL_STYLE, CurtainRailStyle.GALVANIZED));
            var owner = (StripCurtainBlockEntity) level.getBlockEntity(top);
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            var extend = hit(top, direction, .125, .97);
            var shorten = hit(top, direction, .875, .97);
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, shorten)).consumesAction()
                            && height(level.getBlockState(top)) == 1, "A one-block curtain cannot shrink further");
            level.setBlockAndUpdate(top.below(), Blocks.STONE.defaultBlockState());
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, extend)).consumesAction()
                            && height(level.getBlockState(top)) == 1 && level.getBlockState(top.below()).is(Blocks.STONE),
                    "The rail never extends into a solid obstruction");
            level.removeBlock(top.below(), false);
            for (int strip = 0; strip < STRIPS; strip++) {
                var targeted = hit(top, direction, (strip + .5) / STRIPS, .65);
                helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, targeted)).consumesAction()
                                && !owner.hasStrip(strip), "Wrench targets the requested strip in either orientation");
            }
            helper.assertTrue(owner.strips() == 0 && level.getBlockState(top).getShape(level, top).min(Direction.Axis.Y) == 15 / 16.0,
                    "Removing all the strips leaves the mounting rail and its outline");
            for (int h = 2; h <= MAX_HEIGHT; h++) {
                var rightSide = h % 2 == 0 ? extend
                        : new BlockHitResult(shorten.getLocation(), shorten.getDirection().getOpposite(), top, false);
                helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, rightSide)).consumesAction(),
                        "The right side of the rail extends the curtain");
                assertColumn(helper, top.below(h - 1), h);
                helper.assertTrue(owner.strips() == 0 && owner.getBlockState().getValue(FLAP_STYLE) == CurtainFlapStyle.BLUE
                                && owner.getBlockState().getValue(RAIL_STYLE) == CurtainRailStyle.GALVANIZED,
                        "Length adjustment preserves the styles and missing strips");
            }
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, extend)).consumesAction()
                            && level.isEmptyBlock(top.below(MAX_HEIGHT)), "The length cap cannot be bypassed with the wrench");
            var tag = owner.saveWithoutMetadata(level.registryAccess());
            var restored = new StripCurtainBlockEntity(top, owner.getBlockState());
            restored.loadWithComponents(tag, level.registryAccess());
            helper.assertTrue(restored.strips() == 0, "The empty strip mask survives serialization");
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, shorten)).consumesAction()
                            && level.isEmptyBlock(top.below(MAX_HEIGHT - 1)), "Shortening removes only the obsolete tail");
            var item = new ItemStack(curtain);
            player.setItemInHand(InteractionHand.MAIN_HAND, item);
            var slot = hit(top, direction, .375, .97);
            helper.assertTrue(level.getBlockState(top).useItemOn(item, level, player, InteractionHand.MAIN_HAND, slot).consumesAction()
                            && owner.strips() == 2 && item.getCount() == 1,
                    "Using the curtain item at a missing rail slot restores only that strip without consuming the item");
            helper.assertTrue(level.getBlockState(top.below()).getShape(level, top.below()).toAabbs().size() == 1,
                    "The lower selection outline contains only the restored strip");
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            int before = player.getInventory().countItem(curtain.asItem());
            player.setShiftKeyDown(true);
            helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, extend)).consumesAction()
                            && player.getInventory().countItem(curtain.asItem()) == before + 1,
                    "Unpaid extensions never return items");
            for (int y = 0; y < MAX_HEIGHT; y++) helper.assertTrue(level.isEmptyBlock(top.below(y)), "Removal leaves no orphan sections");
            player.setShiftKeyDown(false);
            level.setBlockAndUpdate(top, curtain.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, direction));
            wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, extend));
            wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, extend));
            level.destroyBlock(top, true);
            helper.assertTrue(level.isEmptyBlock(top.below()) && level.isEmptyBlock(top.below(2)),
                    "Breaking the only paid anchor also removes its unpaid tail");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainRailCentreRestoresOnlyItsOwnStrips(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 28, 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var wrench = AllItems.WRENCH.asStack();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        for (var axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis)
                    .setValue(IndustrialSteelSheetBlock.POSITION, axis == Direction.Axis.X
                            ? IndustrialSteelSheetBlock.Position.PIXEL_3 : IndustrialSteelSheetBlock.Position.FAR)
                    .setValue(FLAP_STYLE, CurtainFlapStyle.AMBER).setValue(RAIL_STYLE, CurtainRailStyle.GALVANIZED);
            var neighbourPos = axis == Direction.Axis.X ? pos.south() : pos.east();
            level.setBlockAndUpdate(pos, state);
            level.setBlockAndUpdate(neighbourPos, state);
            var neighbour = (StripCurtainBlockEntity) level.getBlockEntity(neighbourPos);
            neighbour.setStrips(8);
            var curtain = (StripCurtainBlockEntity) level.getBlockEntity(pos);
            helper.assertTrue(useWrench(player, wrench, railHit(state, pos, .125)), "The outer right still extends the curtain");
            var extended = level.getBlockState(pos);
            helper.assertTrue(height(extended) == 2, "The curtain can be extended outside the centre region");
            int inventory = player.getInventory().countItem(block.asItem());

            for (int mask : new int[]{14, 5, 0, ALL_STRIPS}) {
                for (double centre : new double[]{6 / 16.0, .5, 10 / 16.0}) {
                    curtain.setStrips(mask);
                    helper.assertTrue(useWrench(player, wrench, railHit(extended, pos, centre)), "The centre is a wrench target");
                    helper.assertTrue(curtain.strips() == ALL_STRIPS && level.getBlockState(pos) == extended
                                    && neighbour.strips() == 8
                                    && curtain.getUpdateTag(level.registryAccess()).getByte("Strips") == ALL_STRIPS,
                            "Centre wrenching restores only the targeted module and preserves its length and finishes");
                    helper.assertTrue(!level.getBlockState(pos.below()).getShape(level, pos.below()).isEmpty(),
                            "Selection returns on the lower section immediately");
                }
            }
            helper.assertTrue(player.getInventory().countItem(block.asItem()) == inventory,
                    "Restoring strips neither consumes nor returns curtain items");
            helper.assertTrue(useWrench(player, wrench, railHit(extended, pos, .875)) && level.isEmptyBlock(pos.below()),
                    "The outside left can still shorten the curtain");
            player.setShiftKeyDown(true);
            helper.assertTrue(useWrench(player, wrench, railHit(extended, pos, .5))
                            && level.isEmptyBlock(pos) && neighbour.strips() == 8
                            && player.getInventory().countItem(block.asItem()) == inventory + 1,
                    "Shift-wrenching the centre still removes the complete module");
            player.setShiftKeyDown(false);
            level.removeBlock(neighbourPos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainIndividualLengthsRoundTripAndClamp(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var wrench = AllItems.WRENCH.asStack();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var top = helper.absolutePos(new BlockPos(2, 31, 2));
        for (var axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            var state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, axis)
                    .setValue(FLAP_STYLE, CurtainFlapStyle.RIBBED).setValue(RAIL_STYLE, CurtainRailStyle.GALVANIZED);
            level.setBlockAndUpdate(top, state);
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            for (int i = 0; i < 3; i++) useWrench(player, wrench, railHit(state, top, .125));
            var curtain = owner(level, top, level.getBlockState(top));
            curtain.applySettings(StripCurtainBlockEntity.Settings.standard(CurtainArrangement.SPACED), ALL_STRIPS);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, wrench);
            for (int strip = 0; strip < STRIPS; strip++) {
                var hit = hit(top, axis, (strip + .5) / STRIPS, .65);
                for (int click = 0; click <= strip; click++)
                    helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, hit)).consumesAction(),
                            "The off-hand wrench adjusts only the targeted strip");
                helper.assertTrue(curtain.stripLength(strip) == strip + 1, "Lengths cycle independently with a full-length reset");
            }
            helper.assertTrue(curtain.stripsAt(top.below(3)) == 8
                            && targetedStrip(curtain, top.below(2), hit(top.below(2), axis, .125, .5).getLocation()) == -1,
                    "Short strips leave the lower selection region clear");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            useWrench(player, wrench, hit(top, axis, .125, .65));
            helper.assertTrue(!curtain.hasStrip(0) && curtain.stripLength(0) == 1, "Removing a strip preserves its configured length");
            useWrench(player, wrench, railHit(state, top, .5));
            helper.assertTrue(curtain.hasStrip(0) && curtain.stripLength(0) == 1, "Restoring a strip preserves its configured length");
            useWrench(player, wrench, railHit(state, top, .875));
            useWrench(player, wrench, railHit(state, top, .875));
            useWrench(player, wrench, railHit(state, top, .125));
            var loaded = new StripCurtainBlockEntity(top, curtain.getBlockState());
            loaded.loadWithComponents(curtain.getUpdateTag(level.registryAccess()), level.registryAccess());
            helper.assertTrue(loaded.stripLength(0) == 1 && loaded.stripLength(2) == 2 && loaded.stripLength(3) == 3
                            && loaded.arrangement() == CurtainArrangement.SPACED,
                    "Custom lengths clamp permanently, inherited strips grow, and the settings serialize");
            level.removeBlock(top, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainArrangementSharesRenderingAndTargetingGeometry(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var pos = helper.absolutePos(new BlockPos(2, 33, 2));
        var state = block.defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        var curtain = owner(level, pos, state);
        for (var arrangement : CurtainArrangement.values()) {
            curtain.applySettings(StripCurtainBlockEntity.Settings.standard(arrangement), ALL_STRIPS);
            for (int strip = 0; strip < STRIPS; strip++) {
                var span = curtain.logicalSpan(strip);
                double plane = CurtainStripGeometry.stripPlane(plane(state), span);
                var centre = Vec3.atLowerCornerOf(pos).add(span.center(), .5, plane);
                helper.assertTrue(span.min() >= 0 && span.max() <= 1 && targetedStrip(curtain, pos, centre) == strip,
                        "Every arrangement stays within the rail and targets each visible strip");
            }
            double seam = curtain.logicalSpan(0).max() - curtain.logicalSpan(1).min();
            helper.assertTrue(arrangement == CurtainArrangement.OVERLAPPING ? seam > 0 : seam < 0,
                    "Only Overlapping covers the seams between strips");
            if (arrangement == CurtainArrangement.OVERLAPPING) {
                double normal = CurtainStripGeometry.stripPlane(plane(state), curtain.logicalSpan(1));
                var intersection = Vec3.atLowerCornerOf(pos).add(.25, .5, normal + CurtainStripGeometry.HALF_THICKNESS);
                helper.assertTrue(targetedStrip(curtain, pos, intersection) == 1,
                        "Overlapping strips select deterministically from the geometry on the hit side");
            }
        }
        var ordinary = CurtainFlapStyle.OPAQUE.profile();
        var heavy = CurtainFlapStyle.HEAVY_RUBBER.profile();
        helper.assertTrue(heavy.entity < ordinary.entity && heavy.item < ordinary.item && heavy.airflow < ordinary.airflow
                        && heavy.rebound < ordinary.rebound && heavy.rate < ordinary.rate && heavy.decay[5] < ordinary.decay[5],
                "Heavy Rubber has weaker contact and wind responses, slower movement, and stronger damping");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainSlidingRailManualPowerAndPersistence(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 35, 2));
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var state = block.defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING);
        level.setBlockAndUpdate(pos, state);
        level.setBlockAndUpdate(pos.west(2), state);
        var curtain = owner(level, pos, state);
        var other = owner(level, pos.west(2), state);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        curtain.setStrips(5);
        helper.assertTrue(block.useWithoutItem(state, level, pos, player, railHit(state, pos, .5)).consumesAction()
                        && curtain.isOpen() && !other.isOpen(), "An empty hand opens just the targeted sliding module");
        helper.assertTrue(curtain.logicalSpan(2).max() < .3
                        && targetedStrip(curtain, pos, hit(pos, axis(state), .75, .6).getLocation()) == -1,
                "Open strips bundle to the left and the other side is clear of targeting geometry");
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.OFF_HAND, wrench);
        var right = railHit(state, pos, .875);
        helper.assertTrue(wrench.useOn(new UseOnContext(player, InteractionHand.OFF_HAND, right)).consumesAction()
                        && curtain.collectRight() && curtain.logicalSpan(2).min() > .7 && curtain.strips() == 5,
                "The off-hand wrench changes collection direction and preserves the strip mask");
        var tag = curtain.saveWithoutMetadata(level.registryAccess());
        var loaded = new StripCurtainBlockEntity(pos, state);
        loaded.loadWithComponents(tag, level.registryAccess());
        helper.assertTrue(loaded.isOpen() && loaded.collectRight() && loaded.strips() == 5,
                "The saved rail restores its open target, direction, and missing strips");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        block.useWithoutItem(state, level, pos, player, railHit(state, pos, .5));
        helper.assertTrue(!curtain.isOpen(), "A second empty-hand use closes an unpowered rail");
        level.setBlockAndUpdate(pos.north(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(curtain.isOpen() && !other.isOpen(), "Redstone opens the rail it powers");
        block.useWithoutItem(state, level, pos, player, railHit(state, pos, .5));
        helper.assertTrue(curtain.isOpen() && level.getSignal(pos, Direction.NORTH) == 0,
                "A powered rail ignores manual toggles and never emits a sensor signal");
        level.removeBlock(pos.north(), false);
        helper.assertTrue(!curtain.isOpen() && curtain.collectRight(), "Power removal closes the rail and preserves its collection direction");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainSensorDetectsPassageAndRefreshesItsPulse(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(2, 39, 2));
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var state = block.defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SENSOR);
        level.setBlockAndUpdate(pos, state);
        var sensor = owner(level, pos, state);
        sensor.setStrips(0);
        helper.assertTrue(!sensor.sensorActive() && state.getLightEmission(level, pos) == 0,
                "The indicator's authoritative state starts inactive and emits no environmental light");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var mob = EntityType.PIG.create(level);
        var dropped = new ItemEntity(level, pos.getX(), pos.getY(), pos.getZ(), new ItemStack(Items.IRON_INGOT));
        moveAcross(state, pos, dropped, true);
        state.entityInside(level, pos, dropped);
        helper.assertTrue(!sensor.sensorActive(), "An item does not trigger the sensor");
        moveAcross(state, pos, player, true);
        state.entityInside(level, pos, player);
        helper.assertTrue(sensor.sensorActive() && level.getSignal(pos, Direction.NORTH) == 15
                        && level.getSignal(pos, Direction.DOWN) == 15 && !level.getBlockState(pos.below()).isSignalSource()
                        && sensor.getUpdateTag(level.registryAccess()).getLong("PulseUntil") > 0
                        && state.getLightEmission(level, pos) == 0,
                "Passing through an empty opening sends strength 15 from the rail on every side");
        var saved = sensor.saveWithoutMetadata(level.registryAccess());
        var reload = new StripCurtainBlockEntity(pos, state);
        reload.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(reload.sensorActive() && reload.strips() == 0, "An active sensor deadline and its missing strips survive serialization");
        helper.runAfterDelay(4, () -> {
            state.entityInside(level, pos, player);
            helper.assertTrue(sensor.saveWithoutMetadata(level.registryAccess()).getLong("PulseUntil") == saved.getLong("PulseUntil"),
                    "Repeated reports of the same crossing do not extend the pulse");
            moveAcross(state, pos, mob, false);
            state.entityInside(level, pos, mob);
            helper.assertTrue(sensor.saveWithoutMetadata(level.registryAccess()).getLong("PulseUntil") > saved.getLong("PulseUntil"),
                    "A mob crossing in the opposite direction extends the pulse");
        });
        helper.runAfterDelay(9, () -> helper.assertTrue(level.getSignal(pos, Direction.NORTH) == 15,
                "The refreshed pulse stays active after the first deadline"));
        helper.runAfterDelay(13, () -> {
            player.zo = player.getZ();
            state.entityInside(level, pos, player);
            helper.assertTrue(level.getSignal(pos, Direction.NORTH) == 0
                            && sensor.getUpdateTag(level.registryAccess()).getLong("PulseUntil") == 0,
                    "The pulse and synchronized indicator expire, and a stationary player cannot retrigger them");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainSlidingAssembliesAreBoundedAndSplit(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        for (var axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            var start = helper.absolutePos(new BlockPos(2, axis == Direction.Axis.X ? 43 : 46, 2));
            var along = axis == Direction.Axis.Z ? Direction.EAST : Direction.NORTH;
            var state = block.defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING)
                    .setValue(BlockStateProperties.HORIZONTAL_AXIS, axis)
                    .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.PIXEL_3);
            var rails = new StripCurtainBlockEntity[8];
            for (int i = 0; i < rails.length; i++) {
                var style = i % 2 == 0 ? CurtainFlapStyle.FROSTED : CurtainFlapStyle.HAZARD;
                rails[i] = installRail(helper, start.relative(along, i), state.setValue(FLAP_STYLE, style));
                helper.assertTrue(rails[i].assemblyWidth() == (i < 6 ? i+1 : i-5),
                        "Adjacent rails join up to six columns, and excess rails begin another assembly");
            }
            rails[3].setStrips(5);
            for (int i = 0; i < 6; i++) {
                helper.assertTrue(rails[i].assemblyIndex() == i && rails[i].assemblyWidth() == 6, "All members agree on stable bounds");
                boolean wasOpen = rails[i].isOpen();
                helper.assertTrue(SlidingRailAssembly.toggle(level, rails[i]) && rails[0].isOpen() != wasOpen
                                && rails[5].isOpen() != wasOpen && !rails[6].isOpen(),
                        "Each member controls its whole assembly and no neighbouring group");
            }
            helper.assertTrue(SlidingRailAssembly.setDirection(level, rails[4], true)
                            && rails[0].collectRight() && rails[5].collectRight(),
                    "Collection direction is shared");
            var normal = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
            for (int i = 0; i < 6; i++) {
                var input = rails[i].getBlockPos().relative(normal);
                level.setBlockAndUpdate(input, Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.assertTrue(rails[0].isOpen() && rails[5].isOpen() && !rails[6].isOpen(),
                        "Redstone at every possible member controls the same six-column assembly");
                level.removeBlock(input, false);
            }
            var one = rails[1].getBlockPos().relative(normal);
            var two = rails[4].getBlockPos().relative(normal);
            level.setBlockAndUpdate(one, Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(two, Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.removeBlock(one, false);
            helper.assertTrue(rails[0].isOpen(), "Any remaining redstone input holds the assembly open");
            level.removeBlock(two, false);
            helper.assertTrue(!rails[0].isOpen(), "Removing the last input closes it");
            SlidingRailAssembly.toggle(level, rails[3]);
            var loaded = new StripCurtainBlockEntity(rails[3].getBlockPos(), rails[3].getBlockState());
            loaded.loadWithComponents(rails[3].saveWithoutMetadata(level.registryAccess()), level.registryAccess());
            helper.assertTrue(loaded.assemblyWidth() == 6 && loaded.assemblyIndex() == 3
                            && loaded.isOpen() && loaded.collectRight() && loaded.strips() == 5,
                    "NBT retains shared assembly state and independent column configuration");
            var pos = rails[2].getBlockPos();
            level.removeBlock(pos, false);
            helper.assertTrue(rails[0].assemblyWidth() == 2 && rails[3].assemblyWidth() == 3
                            && rails[3].assemblyIndex() == 0 && rails[3].strips() == 5,
                    "Removing a middle column reassigns ownership independently on each side");
            helper.assertTrue(!rails[0].isOpen() && !rails[3].isOpen()
                            && SlidingRailAssembly.toggle(level, rails[3]) && !rails[0].isOpen(),
                    "A topology change settles each unpowered assembly closed, and each can operate independently");
            level.removeBlock(rails[3].getBlockPos(), false);
            helper.assertTrue(rails[4].assemblyIndex() == 0 && rails[4].assemblyWidth() == 2,
                    "Removing the controller promotes the next member");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainSlidingAssembliesMergeWithoutOverlappingBounds(GameTestHelper helper) {
        var level = helper.getLevel();
        var start = helper.absolutePos(new BlockPos(2, 50, 2));
        var state = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get().defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING);
        var first = installRail(helper, start, state);
        installRail(helper, start.east(), state);
        SlidingRailAssembly.setDirection(level, first, true);
        var second = installRail(helper, start.east(3), state);
        installRail(helper, start.east(4), state);
        installRail(helper, start.east(2), state);
        helper.assertTrue(first.assemblyWidth() == 5 && second.assemblyIndex() == 3 && second.collectRight(),
                "A valid bridge merges both groups and preserves the first controller's collection direction");
        var last = installRail(helper, start.east(6), state);
        installRail(helper, start.east(7), state);
        var bridge = installRail(helper, start.east(5), state);
        helper.assertTrue(first.assemblyWidth() == 5 && bridge.assemblyWidth() == 1 && last.assemblyWidth() == 2,
                "An oversized bridge becomes its own assembly and preserves both existing groups");
        var offset = installRail(helper, start.west(), state.cycle(IndustrialSteelSheetBlock.POSITION));
        helper.assertTrue(offset.assemblyWidth() == 1 && first.assemblyWidth() == 5,
                "A different pixel offset prevents a mechanical connection");
        helper.runAfterDelay(2, () -> {
            SlidingRailAssembly.toggle(level, first);
            var before = second.visualSpan(0, 0).center();
            helper.runAfterDelay(7, () -> {
                double moving = second.visualSpan(0, 0).center();
                helper.assertTrue(moving > before && moving < second.logicalSpan(0).center(), "The strip passes through an intermediate position");
                SlidingRailAssembly.toggle(level, second);
                helper.assertTrue(second.visualSpan(0, 0).center() == moving, "Reversal preserves the current strip position");
            });
            helper.runAfterDelay(39, () -> {
                helper.assertTrue(second.visualSpan(0, 0).center() == before, "The strip settles beneath its original rail");
                helper.succeed();
            });
        });
    }

    private static StripCurtainBlockEntity installRail(GameTestHelper helper, BlockPos pos, BlockState state) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        level.setBlockAndUpdate(pos, state);
        block.setPlacedBy(level, pos, state, null, ItemStack.EMPTY);
        return owner(level, pos, state);
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainCollectedCarriersFitTheTrackAtEveryOffset(GameTestHelper helper) {
        for (int width = 2; width <= SlidingRailAssembly.MAX_WIDTH; width++) {
            for (int pixel = 0; pixel < 16; pixel++) {
                double plane = (pixel + .5) / 16;
                double railStart = Math.min(pixel, 14) / 16.0;
                for (boolean right : new boolean[]{false, true}) {
                    double previousFace = Double.NEGATIVE_INFINITY;
                    for (int column = 0; column < width; column++) {
                        var arrangement = CurtainArrangement.values()[column % CurtainArrangement.values().length];
                        for (int strip = 0; strip < STRIPS; strip++) {
                            var span = CurtainStripGeometry.collected(arrangement, right, column, width, strip, plane);
                            double depth = CurtainStripGeometry.stripPlane(plane, span);
                            double local = span.center() + column - (right ? width - 1 : 0);
                            helper.assertTrue(depth - .36 / 16 >= railStart + .32 / 16
                                            && depth + .36 / 16 <= railStart + 1.68 / 16
                                            && local >= 0 && local <= 1,
                                    "Each carrier remains inside the channel at the selected end");
                            helper.assertTrue(depth - span.halfThickness() > previousFace,
                                    "Collected strips occupy separate depth layers");
                            previousFace = depth + span.halfThickness();
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainCollectedWrenchTargetsTheSourceAcrossAChunkBoundary(GameTestHelper helper) {
        var level = helper.getLevel();
        var seed = helper.absolutePos(new BlockPos(2, 54, 2));
        var pos = seed.offset(15 - (seed.getX() & 15), 0, 0);
        var state = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get().defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING);
        var left = installRail(helper, pos, state);
        var right = installRail(helper, pos.east(), state.setValue(FLAP_STYLE, CurtainFlapStyle.RIBBED));
        right.setStrips(4);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        helper.assertTrue(useWrench(player, wrench, railHit(state, pos.east(), .125))
                        && height(right.getBlockState()) == 2,
                "The source column can leave a strip hanging lower than the destination");
        helper.assertTrue(left.assemblyWidth() == 2 && SlidingRailAssembly.toggle(level, right),
                "A mixed-material assembly works across the chunk boundary");
        helper.runAfterDelay(22, () -> {
            var span = right.logicalSpan(2);
            double z = CurtainStripGeometry.stripPlane(plane(state), span);
            var point = Vec3.atLowerCornerOf(pos).add(span.center() + 1, .6, z + span.halfThickness());
            var hit = new BlockHitResult(point, Direction.SOUTH, pos, false);
            helper.assertTrue(level.getBlockState(pos.east()).getShape(level, pos.east()).min(Direction.Axis.Y) >= 15 / 16.0
                            && level.getBlockState(pos).getShape(level, pos).min(Direction.Axis.Y) == 0,
                    "The outline follows the bundle to the destination while the source rail remains targetable");
            var outline = slidingSelectionOutline(level, hit);
            var railOutline = slidingSelectionOutline(level, railHit(state, pos, .5));
            var railBox = level.getBlockState(pos).getCollisionShape(level, pos).bounds().move(pos);
            helper.assertTrue(outline != null && outline.minY == pos.getY() - 1 && outline.maxY == pos.getY() + 15 / 16.0
                            && railBox.equals(railOutline),
                    "One box wraps the collected bundle, and a rail hit highlights only the rail");
            helper.assertTrue(useWrench(player, wrench, hit) && right.strips() == 0 && left.strips() == ALL_STRIPS,
                    "Wrenching a collected strip removes it from its original column only");
            var shortened = slidingSelectionOutline(level, hit);
            helper.assertTrue(shortened != null && shortened.minY == pos.getY() && shortened.maxX < outline.maxX,
                    "Removing the outermost long strip tightens the box immediately");
            useWrench(player, wrench, railHit(state, pos.east(), .5));
            helper.assertTrue(right.strips() == ALL_STRIPS, "The source rail restores its collected strips");
            int before = player.getInventory().countItem(state.getBlock().asItem());
            player.setShiftKeyDown(true);
            var ownedHit = new BlockHitResult(point, Direction.SOUTH, pos, false);
            helper.assertTrue(useWrench(player, wrench, ownedHit) && level.isEmptyBlock(pos.east())
                            && level.getBlockState(pos).is(state.getBlock())
                            && player.getInventory().countItem(state.getBlock().asItem()) == before + 1,
                    "Shift-wrenching the collected strip removes and refunds only its column");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainCentreOpeningAssignsEveryStripAcrossAllWidths(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var state = block.defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING);
        var start = helper.absolutePos(new BlockPos(2, 57, 2));
        for (int width = 1; width <= SlidingRailAssembly.MAX_WIDTH; width++) {
            var first = start.above(2 * width);
            for (int column = 0; column < width; column++)
                installRail(helper, first.east(column), state.setValue(FLAP_STYLE,
                        column % 2 == 0 ? CurtainFlapStyle.BLUE : CurtainFlapStyle.HEAVY_RUBBER));
            var controller = owner(level, first, state);
            helper.assertTrue(SlidingRailAssembly.configure(level, controller, CurtainCollection.CENTRE, false)
                    && SlidingRailAssembly.toggle(level, controller), "Centre opening is available at every width");
            for (int column = 0; column < width; column++) {
                var rail = owner(level, first.east(column), state);
                rail.setStrips(13);
                for (int strip = 0; strip < STRIPS; strip++) {
                    boolean left = column * STRIPS + strip < width * STRIPS / 2;
                    double target = rail.logicalSpan(strip).center() + column;
                    helper.assertTrue(left ? target < .5 : target > width - .5,
                            "Each strip follows its original half even in an odd-width assembly with missing strips");
                }
                helper.assertTrue(rail.slideState().direction() == CurtainCollection.CENTRE,
                        "The centre collection setting is assembly-wide");
            }
            helper.assertTrue(SlidingRailAssembly.toggle(level, controller)
                            && controller.logicalSpan(0).equals(CurtainStripGeometry.closed(CurtainArrangement.STANDARD, 0)),
                    "Every strip targets its original position on closing");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainAnalogueUsesHighestInputAndPreservesGeometry(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var state = block.defaultBlockState().setValue(RAIL_STYLE, CurtainRailStyle.SLIDING);
        var pos = helper.absolutePos(new BlockPos(2, 73, 2));
        var first = installRail(helper, pos, state);
        var second = installRail(helper, pos.east(), state);
        var a = pos.north();
        var b = pos.east().north();
        level.setBlockAndUpdate(a.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(b.below(), Blocks.STONE.defaultBlockState());
        var input = Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE.defaultBlockState();
        level.setBlockAndUpdate(a, input.setValue(BlockStateProperties.POWER, 4));
        helper.assertTrue(first.slideProgress() == 15 && second.slideProgress() == 15, "Binary mode opens fully under any power");
        for (var direction : CurtainCollection.values()) {
            SlidingRailAssembly.configure(level, second, direction, true);
            for (int power = 0; power <= 15; power++) {
                level.setBlockAndUpdate(a, input.setValue(BlockStateProperties.POWER, power));
                var closed = CurtainStripGeometry.closed(first.arrangement(), 0);
                var collected = CurtainStripGeometry.collected(first.arrangement(), direction, 0, 2, 0, plane(state));
                helper.assertTrue(first.slideProgress() == power && second.slideProgress() == power
                                && first.logicalSpan(0).equals(closed.lerp(collected, power / 15f)),
                        "Every vanilla signal strength selects proportional positions in every direction");
            }
        }
        level.setBlockAndUpdate(a, input.setValue(BlockStateProperties.POWER, 4));
        level.setBlockAndUpdate(b, input.setValue(BlockStateProperties.POWER, 10));
        helper.assertTrue(first.slideProgress() == 10 && !SlidingRailAssembly.toggle(level, first),
                "The highest signal wins and manual toggles yield to redstone");
        level.removeBlock(b, false);
        helper.assertTrue(first.slideProgress() == 4, "Removing the stronger input leaves the weaker one in control");
        level.removeBlock(a, false);
        helper.assertTrue(second.slideProgress() == 0 && SlidingRailAssembly.toggle(level, first)
                && second.slideProgress() == 15, "Unpowered manual controls still toggle fully");
        var reloaded = new StripCurtainBlockEntity(pos, state);
        reloaded.loadWithComponents(first.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(reloaded.slideState().equals(first.slideState()), "Mode, direction, and manual target survive saving");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainIndividualMaterialsAreAppliedAndRestored(GameTestHelper helper) {
        var level = helper.getLevel();
        var item = (StripCurtainItem) ModBlocks.INDUSTRIAL_STRIP_CURTAIN.asItem();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(new BlockPos(2, 76, 2));
        var state = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get().defaultBlockState().setValue(FLAP_STYLE, CurtainFlapStyle.FROSTED);
        var curtain = installRail(helper, pos, state);
        var targeted = hit(pos, axis(state), .125, .6);
        var placementHelper = new StripCurtainPlacementHelper();
        var placeable = item.configuredStack(CurtainFlapStyle.AMBER, CurtainRailStyle.INDUSTRIAL, CurtainArrangement.STANDARD);
        player.setItemInHand(InteractionHand.MAIN_HAND, placeable);
        var placement = placementHelper.getOffset(player, level, state, pos, targeted);
        helper.assertTrue(placement.isSuccessful(), "The main-hand preview still works when aiming directly at a flap");
        helper.assertTrue(state.useItemOn(placeable, level, player, InteractionHand.MAIN_HAND, targeted).consumesAction()
                        && placeable.isEmpty() && curtain.flapStyle(0) == CurtainFlapStyle.FROSTED
                        && level.getBlockState(placement.getBlockPos()).getValue(FLAP_STYLE) == CurtainFlapStyle.AMBER,
                "Main-hand use places the previewed curtain without replacing the hit flap");
        level.removeBlock(placement.getBlockPos(), false);
        for (var material : CurtainFlapStyle.values()) {
            var stack = item.configuredStack(material, CurtainRailStyle.SLIDING, CurtainArrangement.SPACED, true);
            player.setItemInHand(InteractionHand.OFF_HAND, stack);
            helper.assertTrue(!placementHelper.getOffset(player, level, state, pos, targeted, stack).isSuccessful()
                            && state.useItemOn(stack, level, player, InteractionHand.OFF_HAND, targeted).consumesAction()
                            && stack.getCount() == 1 && curtain.flapStyle(0) == material
                            && curtain.flapStyle(1) == CurtainFlapStyle.FROSTED && !curtain.weighted(),
                    "The off hand replaces only the targeted flap and does not advertise placement");
            if (material == CurtainFlapStyle.WARNING)
                helper.assertTrue(curtain.warningStrip(0), "An explicit warning strip can appear anywhere");
        }
        var saved = new StripCurtainBlockEntity(pos, state);
        saved.loadWithComponents(curtain.saveWithoutMetadata(level.registryAccess()), level.registryAccess());
        helper.assertTrue(saved.flapStyle(0) == CurtainFlapStyle.HAZARD, "The material override survives serialization");
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        helper.assertTrue(useWrench(player, wrench, targeted) && !curtain.hasStrip(0)
                        && useWrench(player, wrench, railHit(state, pos, .5)) && curtain.hasStrip(0)
                        && curtain.flapStyle(0) == CurtainFlapStyle.HAZARD,
                "Removing and restoring a strip retains its explicit material");
        var matching = item.configuredStack(CurtainFlapStyle.HAZARD, CurtainRailStyle.INDUSTRIAL, CurtainArrangement.STANDARD);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, matching);
        state.useItemOn(matching, level, player, InteractionHand.OFF_HAND, targeted);
        helper.assertTrue(curtain.flapStyle(0) == CurtainFlapStyle.FROSTED, "Using the effective material again clears the override");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curtain_configuration")
    public static void curtainClipboardTransfersOnlyPermanentSettings(GameTestHelper helper) {
        var level = helper.getLevel();
        var block = ModBlocks.INDUSTRIAL_STRIP_CURTAIN.get();
        var base = block.defaultBlockState();
        var source = helper.absolutePos(new BlockPos(2, 80, 2));
        var destination = source.south(3);
        var sliding = base.setValue(RAIL_STYLE, CurtainRailStyle.SLIDING).setValue(FLAP_STYLE, CurtainFlapStyle.RIBBED);
        var original = installRail(helper, source, sliding);
        installRail(helper, source.east(), sliding);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var wrench = AllItems.WRENCH.asStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
        for (int i = 0; i < 2; i++) useWrench(player, wrench, railHit(sliding, source, .125));
        original.applySettings(new StripCurtainBlockEntity.Settings(5, 1, CurtainArrangement.OVERLAPPING,
                null, (CurtainFlapStyle.HEAVY_RUBBER.ordinal() + 1) | (CurtainFlapStyle.CLEAR.ordinal() + 1) << 8, true), 5);
        SlidingRailAssembly.configure(level, original, CurtainCollection.CENTRE, true);
        SlidingRailAssembly.toggle(level, original);
        var tag = new CompoundTag();
        original.writeToClipboard(level.registryAccess(), tag, Direction.NORTH);
        helper.assertTrue(!tag.contains("RailAssembly") && !tag.contains("SlideProgress") && !tag.contains("PulseUntil"),
                "Assembly membership, current motion and detector state stay outside the clipboard");
        var targetState = base.setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X)
                .setValue(IndustrialSteelSheetBlock.POSITION, IndustrialSteelSheetBlock.Position.PIXEL_3)
                .setValue(RAIL_STYLE, CurtainRailStyle.SENSOR);
        var target = installRail(helper, destination, targetState);
        var neighbour = installRail(helper, destination.north(), targetState.setValue(RAIL_STYLE, CurtainRailStyle.SLIDING));
        neighbour.selectMaterial(0, CurtainFlapStyle.AMBER);
        var previousConfig = new CompoundTag();
        target.writeToClipboard(level.registryAccess(), previousConfig, Direction.EAST);
        level.setBlockAndUpdate(destination.below(2), Blocks.STONE.defaultBlockState());
        helper.assertTrue(!target.readFromClipboard(level.registryAccess(), tag, player, Direction.EAST, false)
                        && target.getBlockState() == targetState && level.isEmptyBlock(destination.below()),
                "Obstruction in the last required slot prevents all changes");
        level.removeBlock(destination.below(2), false);
        var invalid = tag.copy();
        invalid.putInt("StripMaterials", 15);
        helper.assertTrue(!target.readFromClipboard(level.registryAccess(), invalid, player, Direction.EAST, false),
                "Invalid material indices are rejected");
        helper.assertTrue(target.readFromClipboard(level.registryAccess(), tag, player, Direction.EAST, true)
                        && target.getBlockState() == targetState, "Simulation has no side effects");
        helper.assertTrue(target.readFromClipboard(level.registryAccess(), tag, player, Direction.EAST, false), "The complete paste succeeds");
        var result = owner(level, destination, level.getBlockState(destination));
        helper.assertTrue(CurtainClipboard.Configuration.of(result).equals(CurtainClipboard.Configuration.of(original))
                        && axis(result.getBlockState()) == Direction.Axis.X && offset(result.getBlockState()) == 3
                        && !result.isOpen() && result.assemblyWidth() == 2 && original.assemblyWidth() == 2
                        && neighbour.flapStyle(0) == CurtainFlapStyle.AMBER
                        && neighbour.slideState().direction() == CurtainCollection.CENTRE && neighbour.slideState().analogue(),
                "The paste retains destination orientation, joins the local track and shares only assembly settings");
        var weightedItem = result.getBlockState().getCloneItemStack(railHit(result.getBlockState(), destination, .5), level, destination, player);
        helper.assertTrue(StripCurtainItem.weighted(weightedItem) && result.stripLength(0) == 1
                        && result.stripLength(2) == 3 && result.strips() == 5 && result.flapStyle(0) == CurtainFlapStyle.HEAVY_RUBBER,
                "Pick-block and the placed column retain the appropriate weight, lengths, and materials");
        helper.assertTrue(player.getInventory().countItem(block.asItem()) == 0, "Extending a pasted column does not duplicate paid sections");
        helper.assertTrue(result.readFromClipboard(level.registryAccess(), previousConfig, player, Direction.EAST, false)
                        && neighbour.assemblyWidth() == 1 && neighbour.flapStyle(0) == CurtainFlapStyle.AMBER
                        && level.getBlockState(destination).getValue(RAIL_STYLE) == CurtainRailStyle.SENSOR
                        && player.getInventory().countItem(block.asItem()) == 0,
                "Pasting a Sensor Rail detaches this member and shortening unpaid extensions refunds no items");
        helper.succeed();
    }

    private static void moveAcross(BlockState state, BlockPos pos, Entity entity, boolean positive) {
        double direction = positive ? 1 : -1;
        double z = pos.getZ() + plane(state);
        entity.setPos(pos.getX() + .5, pos.getY() + .05, z + direction * .08);
        entity.xo = entity.getX();
        entity.yo = entity.getY();
        entity.zo = z - direction * .08;
    }

    private static BlockHitResult railHit(BlockState state, BlockPos pos, double across) {
        double near = Math.min(offset(state), 14) / 16.0;
        boolean xNormal = axis(state) == Direction.Axis.X;
        var hit = Vec3.atLowerCornerOf(pos).add(xNormal ? near : across, 31 / 32.0, xNormal ? 1 - across : near);
        return new BlockHitResult(hit, xNormal ? Direction.WEST : Direction.NORTH, pos, false);
    }

    private static boolean useWrench(Player player, ItemStack wrench, BlockHitResult hit) {
        return wrench.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
    }

    private static BlockHitResult hit(BlockPos pos, Direction.Axis normal, double across, double y) {
        var relative = normal == Direction.Axis.Z ? new Vec3(across, y, .53) : new Vec3(.53, y, 1 - across);
        return new BlockHitResult(Vec3.atLowerCornerOf(pos).add(relative),
                Direction.fromAxisAndDirection(normal, Direction.AxisDirection.NEGATIVE), pos, false);
    }

    private static int sample(BlockState state, BlockPos lower, Entity entity, double lateral, boolean positive) {
        boolean xNormal = axis(state) == Direction.Axis.X;
        double direction = positive ? 1 : -1;
        double current = plane(state) - direction * (entity.getBbWidth() / 2.0 - .045);
        entity.setPos(lower.getX() + (xNormal ? current : lateral), lower.getY() + .1,
                lower.getZ() + (xNormal ? lateral : current));
        entity.xo = entity.getX() - (xNormal ? direction * .07 : 0);
        entity.zo = entity.getZ() - (xNormal ? 0 : direction * .07);
        return crossingImpulse(state, lower, entity);
    }

}
