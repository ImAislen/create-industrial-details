package com.aislen.createindustrialdetails.content.block.switches;

import com.aislen.createindustrialdetails.CreateIndustrialDetails;
import com.aislen.createindustrialdetails.content.block.cable.CableNetworks;
import com.aislen.createindustrialdetails.content.block.cable.ConsoleIsolation;
import com.aislen.createindustrialdetails.content.block.cable.ControlChannel;
import com.aislen.createindustrialdetails.registry.ModBlocks;
import com.aislen.createindustrialdetails.registry.ModDataComponents;
import com.aislen.createindustrialdetails.registry.ModItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.LinkBehaviour;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

@GameTestHolder(CreateIndustrialDetails.MOD_ID)
@PrefixGameTestTemplate(false)
public class SwitchGameTests {
    @GameTest(template = "empty")
    public static void mountingSlotsAndWrenchAccounting(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var support = test.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        var button = new ItemStack(ModItems.PUSH_BUTTON.get(), 16);
        var toggle = new ItemStack(ModItems.TOGGLE_SWITCH.get(), 16);

        var underside = new BlockHitResult(Vec3.atBottomCenterOf(support), Direction.DOWN, support, false);
        test.assertTrue(!player.click(button, underside).consumesAction() && button.getCount() == 16,
                "A ceiling mount is rejected without consuming the item");

        for (Direction face : SwitchMount.FACES) {
            if (face == Direction.DOWN) continue;
            var pos = support.relative(face);
            var mount = SwitchMount.of(face);
            int buttonsBefore = button.getCount();
            int togglesBefore = toggle.getCount();
            for (int slot = 0; slot < 4; slot++) {
                var stack = (slot & 1) == 0 ? button : toggle;
                var hit = placement(support, mount, slot);
                test.assertTrue(player.click(stack, hit).consumesAction(), "Every slot can be placed on " + face);
                test.assertTrue(!player.click(stack, hit).consumesAction(), "Occupied quadrant refuses another switch");
            }
            var state = level.getBlockState(pos);
            var host = host(test, pos);
            test.assertTrue(state.getValue(SwitchContainerBlock.FACING) == face, "Container retains mounting direction");
            test.assertTrue(button.getCount() == buttonsBefore - 2 && toggle.getCount() == togglesBefore - 2,
                    "Successful placements consume exactly the four new switches");
            test.assertTrue(Block.getDrops(state, level, pos, host).size() == 4, "Breaking the mount drops all four pieces");

            for (int slot = 0; slot < 4; slot++) {
                var hit = targeting(test, player, host, slot);
                var expected = (slot & 1) == 0 ? ModItems.PUSH_BUTTON.get() : ModItems.TOGGLE_SWITCH.get();
                test.assertTrue(state.getCloneItemStack(hit, level, pos, player).is(expected),
                        "Pick block returns the mounted item from the ray hit");
                var axis = face.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
                var shape = host.selection(hit);
                double width = shape.max(axis) - shape.min(axis);
                test.assertTrue(width == ((slot & 1) == 0 ? 3 : 4) / 16.0,
                        "Selection matches the supplied switch base width");
                if ((slot & 1) != 0) {
                    var depth = face.getAxis();
                    test.assertTrue(shape.max(depth) - shape.min(depth) == .5 / 16,
                            "Toggle targets only the half-pixel-thick backplate");
                }
            }

            var wrench = AllItems.WRENCH.asStack();
            var second = targeting(test, player, host, 1);
            player.opened = null;
            player.click(wrench, second);
            test.assertTrue(player.opened == null, "A normal wrench click does not open configuration");
            test.assertTrue(player.sneakClickEmpty(second).consumesAction() && player.opened != null
                            && host.instance(1).signal == 0,
                    "Sneak-clicking empty-handed opens configuration without operating the switch");
            player.opened.setCarried(new ItemStack(Items.COPPER_INGOT, 5));
            player.opened.clicked(SwitchMenu.FIRST_FREQUENCY_SLOT, 0, ClickType.PICKUP, player);
            test.assertTrue(host.instance(1).configuration.first().is(Items.COPPER_INGOT)
                            && host.instance(1).configuration.first().getCount() == 1
                            && player.opened.getCarried().getCount() == 5 && !host.instance(0).configuration.wireless(),
                    "Only the selected slot receives a one-item ghost copy");

            player.setShiftKeyDown(true);
            for (int slot = 0; slot < 4; slot++) {
                var expected = (slot & 1) == 0 ? ModItems.PUSH_BUTTON.get() : ModItems.TOGGLE_SWITCH.get();
                int count = player.getInventory().countItem(expected);
                test.assertTrue(player.click(wrench, targeting(test, player, host, slot)).consumesAction(),
                        "Sneak-wrench removes a single ray-targeted switch");
                test.assertTrue(player.getInventory().countItem(expected) == count + 1,
                        "Survival wrench returns exactly one matching item");
                if (slot == 0) {
                    test.assertTrue(host.instance(1).configuration.first().is(Items.COPPER_INGOT),
                            "Removing a neighboring switch preserves its frequency");
                }
                test.assertTrue(slot == 3 ? level.getBlockState(pos).isAir() : host.drops().size() == 3 - slot,
                        "Container lasts until the last occupied slot is removed");
            }
            player.setShiftKeyDown(false);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void removedSlotInvalidatesItsConfigurationMenu(GameTestHelper test) {
        var player = new SwitchPlayer(test);
        var pos = floorMount(test, player, SwitchType.PUSH_BUTTON, SwitchType.TOGGLE_SWITCH);
        var host = host(test, pos);
        var wrench = AllItems.WRENCH.asStack();
        var hit = targeting(test, player, host, 1);
        player.sneakClickEmpty(hit);
        var menu = player.opened;
        test.assertTrue(menu != null && menu.stillValid(player), "The menu starts bound to the targeted switch");
        player.setShiftKeyDown(true);
        player.click(wrench, hit);
        player.setShiftKeyDown(false);
        player.click(new ItemStack(ModItems.TOGGLE_SWITCH.get()), placement(pos.below(), SwitchMount.TOP, 1));
        menu.setCarried(new ItemStack(Items.DIAMOND));
        menu.clicked(SwitchMenu.FIRST_FREQUENCY_SLOT, 0, ClickType.PICKUP, player);
        test.assertTrue(!menu.stillValid(player) && !host.instance(1).configuration.wireless(),
                "A stale menu cannot configure a replacement of the same type in the same slot");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void buttonsReleaseIndependently(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = floorMount(test, player, SwitchType.PUSH_BUTTON, SwitchType.PUSH_BUTTON);
        var host = host(test, pos);
        var first = targeting(test, player, host, 0);
        var second = targeting(test, player, host, 1);
        long start = level.getGameTime();
        player.click(ItemStack.EMPTY, first);
        test.assertTrue(host.instance(0).nextTick == start + 20 && host.instance(1).signal == 0,
                "The first button activates alone for twenty ticks");
        test.assertTrue(level.getDirectSignalTo(pos.below()) == 15, "Switches power the supporting block");
        test.runAfterDelay(7, () -> player.click(ItemStack.EMPTY, second));
        test.runAfterDelay(10, () -> {
            player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
            test.assertTrue(host.instance(0).nextTick == start + 20, "Pressing an active button leaves its deadline alone");
        });
        test.runAfterDelay(19, () -> test.assertTrue(host.instance(0).signal == 15 && host.instance(1).signal == 15,
                "Both buttons still transmit before the first deadline"));
        test.runAfterDelay(21, () -> test.assertTrue(host.instance(0).signal == 0 && host.instance(1).signal == 15
                && level.getDirectSignalTo(pos.below()) == 15, "Only the earlier press expires at the first deadline"));
        test.runAfterDelay(28, () -> {
            test.assertTrue(host.instance(1).signal == 0 && level.getDirectSignalTo(pos.below()) == 0,
                    "The second deadline withdraws the remaining vanilla output");
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void wirelessRoutingReconfigurationAndSupportLoss(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = floorMount(test, player, SwitchType.TOGGLE_SWITCH, SwitchType.TOGGLE_SWITCH);
        var firstLink = receiver(test, pos.east(2));
        var secondLink = receiver(test, pos.south(2));
        var host = host(test, pos);
        var firstChannel = new ItemStack(Items.QUARTZ);
        var secondChannel = new ItemStack(Items.AMETHYST_SHARD);
        test.runAfterDelay(5, () -> {
            var link = firstLink.getBehaviour(LinkBehaviour.TYPE);
            link.setFrequency(true, firstChannel);
            secondLink.getBehaviour(LinkBehaviour.TYPE).setFrequency(true, secondChannel);
            player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
            player.click(ItemStack.EMPTY, targeting(test, player, host, 1));
            host.setFrequency(0, 0, firstChannel);
            test.assertTrue(firstLink.getReceivedSignal() == 15 && level.getDirectSignalTo(pos.below()) == 15,
                    "Wireless routing is independent of the unconfigured switch");
            player.click(ItemStack.EMPTY, targeting(test, player, host, 1));
            test.assertTrue(firstLink.getReceivedSignal() == 15 && level.getDirectSignalTo(pos.below()) == 0,
                    "An active wireless switch has no vanilla output");
            host.setFrequency(0, 1, new ItemStack(Items.BRICK));
            test.assertTrue(firstLink.getReceivedSignal() == 0 && level.getDirectSignalTo(pos.below()) == 0,
                    "Adding a second frequency with no receiver withdraws the old signal without vanilla fallback");
            host.setFrequency(0, 1, ItemStack.EMPTY);
            test.assertTrue(firstLink.getReceivedSignal() == 15, "Clearing the second frequency rejoins the original link");
            player.click(ItemStack.EMPTY, targeting(test, player, host, 1));
            host.setFrequency(1, 0, firstChannel);
            var network = Create.REDSTONE_LINK_NETWORK_HANDLER.getNetworkOf(level, link);
            test.assertTrue(network.stream().filter(actor -> actor.getLocation().equals(pos)).count() == 2,
                    "Both slots register independently on the same frequency and at the same position");
            host.setFrequency(0, 0, secondChannel);
            test.assertTrue(firstLink.getReceivedSignal() == 15 && secondLink.getReceivedSignal() == 15,
                    "Reconfiguring an active switch publishes to its new frequency immediately");

            player.setShiftKeyDown(true);
            player.click(AllItems.WRENCH.asStack(), targeting(test, player, host, 0));
            player.setShiftKeyDown(false);
            test.assertTrue(secondLink.getReceivedSignal() == 0 && firstLink.getReceivedSignal() == 15,
                    "Removal withdraws only the targeted transmitter");
            level.removeBlock(pos.below(), false);
            test.assertTrue(level.getBlockState(pos).isAir() && firstLink.getReceivedSignal() == 0,
                    "Losing the support removes the container and withdraws its remaining signal");
            test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).stream()
                            .filter(entity -> entity.getItem().is(ModItems.TOGGLE_SWITCH.get()))
                            .mapToInt(entity -> entity.getItem().getCount()).sum() == 1,
                    "Support loss drops one item for the remaining slot");
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void savedSwitchesRestoreRoutesAndDeadlines(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = floorMount(test, player, SwitchType.TOGGLE_SWITCH, SwitchType.TOGGLE_SWITCH, SwitchType.PUSH_BUTTON);
        var host = host(test, pos);
        var receiver = receiver(test, pos.east(2));
        var frequency = new ItemStack(Items.IRON_NUGGET);
        test.runAfterDelay(5, () -> {
            receiver.getBehaviour(LinkBehaviour.TYPE).setFrequency(true, frequency);
            for (int slot = 0; slot < 3; slot++) player.click(ItemStack.EMPTY, targeting(test, player, host, slot));
            host.setFrequency(1, 0, frequency);
            var data = host.saveWithoutMetadata(level.registryAccess());
            data.getCompound("Slot0").putInt("Signal", 6);
            test.assertTrue(receiver.getReceivedSignal() == 15, "Configured toggle transmits before reload");

            test.runAfterDelay(8, () -> {
                var state = host.getBlockState();
                level.removeBlockEntity(pos);
                test.assertTrue(receiver.getReceivedSignal() == 0, "Detaching the old block entity unregisters its transmitter");
                var restored = new SwitchContainerBlockEntity(pos, state);
                restored.loadWithComponents(data, level.registryAccess());
                level.setBlockEntity(restored);
                level.getBlockTicks().clearArea(BoundingBox.fromCorners(pos, pos));
                level.scheduleTick(pos, state.getBlock(), 60);
                test.runAfterDelay(2, () -> {
                    test.assertTrue(restored.instance(1).signal == 15 && receiver.getReceivedSignal() == 15,
                            "Reload restores maintained toggle state and wireless configuration");
                    test.assertTrue(restored.instance(2).nextTick == data.getCompound("Slot2").getLong("NextTick")
                                    && level.getDirectSignalTo(pos.below()) == 15,
                            "Reload preserves the original button deadline and highest vanilla strength");
                    test.assertTrue(restored.instance(3) == null, "Empty slot stays empty on reload");
                });
                test.runAfterDelay(13, () -> {
                    test.assertTrue(restored.instance(2).signal == 0 && level.getDirectSignalTo(pos.below()) == 6
                                    && receiver.getReceivedSignal() == 15,
                            "The original deadline resumes and the next-highest eligible strength remains");
                    test.succeed();
                });
            });
        });
    }

    private static BlockPos floorMount(GameTestHelper test, SwitchPlayer player, SwitchType... switches) {
        var support = test.absolutePos(new BlockPos(2, 2, 2));
        test.getLevel().setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        for (int slot = 0; slot < switches.length; slot++) {
            test.assertTrue(player.click(new ItemStack(switches[slot].item()),
                    placement(support, SwitchMount.TOP, slot)).consumesAction(), "Place switch in the floor mount");
        }
        return support.above();
    }

    @GameTest(template = "empty")
    public static void consoleMountsAndReturnsSwitchesInEveryOrientation(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = test.absolutePos(new BlockPos(2, 3, 2));
        var wrench = AllItems.WRENCH.asStack();
        var buttons = new ItemStack(ModItems.PUSH_BUTTON.get(), 12);
        var toggles = new ItemStack(ModItems.TOGGLE_SWITCH.get(), 12);
        var block = ModBlocks.CONTROL_CONSOLE.get();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            placeConsole(test, player, pos, facing);
            var host = host(test, pos);
            var mount = host.mount();
            var console = host.getBlockState();
            test.assertTrue(console.getValue(ControlConsoleBlock.FACING) == facing && host.drops().isEmpty(),
                    "Console faces the player and starts empty");
            var normal = mount.transformVector(0, 1, 0);
            var forward = Vec3.atLowerCornerOf(facing.getNormal());
            test.assertTrue(Math.abs(normal.y - Math.cos(Math.PI / 8)) < 1e-8 && normal.dot(forward) > .38,
                    "Switches protrude normal to the console's 22.5 degree slope");

            for (int slot = 0; slot < 4; slot++) {
                var center = mount.transform(slot, .5, 0, .5);
                var modelDepth = 7 + (1 - center.subtract(new Vec3(.5, 12.1 / 16, .5))
                        .dot(forward) * 16) / Math.cos(Math.PI / 8);
                test.assertTrue(Math.abs(center.y * 16 - (12.1 + Math.sin(Math.PI / 8) * ((slot < 2 ? 12.25 : 6.25) - 7))) < 1e-8,
                        "Each switch base sits on the exact model plane");
                test.assertTrue(Math.abs(modelDepth - (slot < 2 ? 12.25 : 6.25)) < 1e-8,
                        "The two rows are centered on the prescribed plate coordinates");
                var place = consoleRay(test, player, pos, center);
                test.assertTrue(Math.abs(place.getLocation().y - pos.getY() - 10.8575 / 16) < 1e-6,
                        "The ray hits the flat cabinet beneath the rendered panel");
                var stack = (slot & 1) == 0 ? buttons : toggles;
                int count = stack.getCount();
                test.assertTrue(place.getBlockPos().equals(pos) && player.click(stack, place).consumesAction()
                                && stack.getCount() == count - 1,
                        "Ray onto the slanted plate installs exactly one switch on " + facing);
                test.assertTrue(!player.click(stack, place).consumesAction() && stack.getCount() == count - 1,
                        "An occupied console slot refuses another switch");
                var hit = targeting(test, player, host, slot);
                test.assertTrue(console.getCloneItemStack(hit, level, pos, player).is(stack.getItem()),
                        "Pick-block identifies the individual installed switch");
            }
            test.assertTrue(Block.getDrops(console, level, pos, host).size() == 5,
                    "Breaking a populated console returns the console and four switches");
            test.assertTrue(console.getShape(level, pos) == console.getCollisionShape(level, pos),
                    "Populated consoles use only the cabinet's rectangular collision and selection shape");

            player.click(ItemStack.EMPTY, targeting(test, player, host, 1));
            test.assertTrue(host.instance(1).signal == 15 && host.instance(0).signal == 0,
                    "A targeted toggle changes independent of its neighbors");
            test.assertTrue(!console.isSignalSource() && host.vanillaSignal() == 0,
                    "An active unconfigured console switch cannot emit vanilla redstone");
            targeting(test, player, host, 1);

            player.setShiftKeyDown(true);
            for (int slot = 0; slot < 4; slot++) {
                var item = host.instance(slot).type.item();
                int returned = player.getInventory().countItem(item);
                test.assertTrue(player.click(wrench, targeting(test, player, host, slot)).consumesAction()
                                && player.getInventory().countItem(item) == returned + 1,
                        "Sneak-wrench returns only the targeted switch");
            }
            test.assertTrue(level.getBlockState(pos) == console && host.drops().isEmpty(),
                    "Removing the last switch leaves the console body");
            int returned = player.getInventory().countItem(block.asItem());
            test.assertTrue(player.click(wrench, consoleBodyHit(test, player, host)).consumesAction()
                            && level.getBlockState(pos).isAir()
                            && player.getInventory().countItem(block.asItem()) == returned + 1,
                    "Sneak-wrench on the body returns the console to survival inventory");
            player.setShiftKeyDown(false);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void consoleRaysResolveAtLargeCoordinates(GameTestHelper test) {
        // The original intermittent failure was in a fixture at this chunk corner.
        var pos = new BlockPos(-8878481, -57, 14303712);
        var origin = Vec3.atLowerCornerOf(pos);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var geometry = ControlConsoleGeometry.of(facing);
            var front = Vec3.atLowerCornerOf(facing.getNormal());
            for (int slot = 0; slot < SwitchMount.SLOT_COUNT; slot++) {
                var target = origin.add(geometry.mount.transform(slot, .5, 0, .5));
                for (double lean : new double[]{0, .35}) {
                    var offset = front.scale(lean).add(0, .6, 0);
                    var eye = target.add(offset);
                    var hit = geometry.body(false, true).clip(eye, target.subtract(offset), pos);
                    test.assertTrue(hit != null
                                    && geometry.placementSlot(hit.getLocation().subtract(origin), eye.subtract(origin)) == slot,
                            "The flat cabinet resolves slot " + slot + " for " + facing + " at viewing offset " + lean);
                }
            }
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void consoleCornersKeepFourSlotsAndLinkBothArms(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var middle = test.absolutePos(new BlockPos(2, 3, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            for (boolean inner : new boolean[]{true, false}) {
                boolean left = facing == Direction.NORTH || facing == Direction.EAST;
                Direction other = left ? facing.getCounterClockWise() : facing.getClockWise();
                Direction across = inner ? other : other.getOpposite();
                Direction end = inner ? facing : facing.getOpposite();
                var arm = middle.relative(across);
                var turned = middle.relative(end);
                if (left) {
                    placeConsole(test, player, middle, facing);
                    placeConsole(test, player, turned, other);
                } else {
                    placeConsole(test, player, turned, other);
                    placeConsole(test, player, middle, facing);
                }
                var host = host(test, middle);
                test.assertTrue(host.getBlockState().getValue(ControlConsoleBlock.SHAPE)
                                == net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT,
                        "Two perpendicular consoles stay straight");
                placeConsole(test, player, arm, facing);
                var state = host.getBlockState();
                var shape = state.getValue(ControlConsoleBlock.SHAPE);
                test.assertTrue(ControlConsoleBlock.innerCorner(state) == inner
                                && shape != net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT
                                && ControlConsoleBlock.cornerFacing(state) == other,
                        "The third console forms the expected corner");
                test.assertTrue(state.getValue(ControlConsoleBlock.JOIN_LEFT)
                                && state.getValue(ControlConsoleBlock.JOIN_RIGHT)
                                && ControlConsoleBlock.links(state, level.getBlockState(turned), end),
                        "The corner connects both arms");
                for (int slot = 0; slot < SwitchMount.SLOT_COUNT; slot++) {
                    var center = host.mount().transform(slot, .5, 0, .5);
                    var hit = consoleRay(test, player, middle, center);
                    test.assertTrue(hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(middle)
                                    && player.click(new ItemStack(ModItems.TOGGLE_SWITCH.get()), hit).consumesAction()
                                    && host.instance(slot) != null,
                            "A ray on the corner mounts a full-size toggle in slot " + slot);
                    targeting(test, player, host, slot);
                    var corner = ControlConsoleCorner.of(facing, shape);
                    for (double x : new double[]{.3751, .6249}) {
                        for (double z : new double[]{.3751, .6249}) {
                            var foot = host.mount().transform(slot, x, 0, z);
                            int hitSlot = corner.placementSlot(foot.subtract(0, .25, 0), foot.add(0, .25, 0));
                            test.assertTrue(hitSlot == slot,
                                    "Switch " + slot + " on " + state + " has foot " + foot + " in slot " + hitSlot);
                        }
                    }
                }
                player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
                host.setChannel(0, ControlChannel.RED);
                test.assertTrue(CableNetworks.get(level).read(turned).signal(ControlChannel.RED) == 15
                                && CableNetworks.get(level).read(arm).signal(ControlChannel.RED) == 15,
                        "Cable signals travel through both arms");
                level.removeBlock(arm, false);
                test.assertTrue(host.getBlockState().getValue(ControlConsoleBlock.SHAPE)
                                == net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT
                                && host.drops().size() == 4 && host.instance(0).signal == 15,
                        "A disconnected corner straightens without losing its switches");
                level.removeBlock(turned, false);
                level.removeBlock(middle, false);
            }
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void consolesJoinAndRestoreEndWallsInEveryDirection(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var middle = test.absolutePos(new BlockPos(2, 3, 2));
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var left = middle.relative(facing.getCounterClockWise());
            var right = middle.relative(facing.getClockWise());
            placeConsole(test, player, middle, facing);
            var standalone = level.getBlockState(middle).getCollisionShape(level, middle);
            placeConsole(test, player, left, facing);
            placeConsole(test, player, right, facing);
            var joined = level.getBlockState(middle);
            test.assertTrue(joined.getValue(ControlConsoleBlock.JOIN_LEFT)
                            && joined.getValue(ControlConsoleBlock.JOIN_RIGHT)
                            && level.getBlockState(left).getValue(ControlConsoleBlock.JOIN_RIGHT)
                            && level.getBlockState(right).getValue(ControlConsoleBlock.JOIN_LEFT),
                    "The middle and both ends have the appropriate joins when facing " + facing);
            test.assertTrue(joined.getCollisionShape(level, middle) != standalone
                            && joined.getShape(level, middle) == joined.getCollisionShape(level, middle),
                    "Linked consoles use the wall-free rectangular cabinet shape for collision and selection");
            level.removeBlock(left, false);
            test.assertTrue(!level.getBlockState(middle).getValue(ControlConsoleBlock.JOIN_LEFT),
                    "Removing the neighbor restores the exposed end wall");
            placeConsole(test, player, left, facing.getOpposite());
            test.assertTrue(!level.getBlockState(middle).getValue(ControlConsoleBlock.JOIN_LEFT),
                    "A mismatched console keeps the wall between them");
            level.removeBlock(right, false);
            test.assertTrue(level.getBlockState(middle).getCollisionShape(level, middle) == standalone,
                    "The isolated collision shape is restored after unlinking both sides");
            level.removeBlock(left, false);
            level.removeBlock(middle, false);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void consoleChannelsLinkSidewaysAndRestoreWithWireless(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = test.absolutePos(new BlockPos(2, 3, 2));
        var peer = pos.east();
        var other = pos.west();
        placeConsole(test, player, pos, Direction.NORTH);
        placeConsole(test, player, peer, Direction.NORTH);
        placeConsole(test, player, other, Direction.SOUTH);
        var linkReceiver = receiver(test, pos.south(2));
        // Parallel GameTests share Create's wireless network. Keep this frequency unique to the fixture.
        var frequency = new ItemStack(Items.PRISMARINE_CRYSTALS);
        var host = host(test, pos);
        var mount = host.mount();
        for (int slot = 0; slot < 2; slot++) {
            test.assertTrue(player.click(new ItemStack(slot == 0 ? ModItems.TOGGLE_SWITCH.get() : ModItems.PUSH_BUTTON.get()),
                    consoleRay(test, player, pos, mount.transform(slot, .5, 0, .5)))
                    .consumesAction(), "Mixed switches install on the console");
        }
        test.runAfterDelay(5, () -> {
            linkReceiver.getBehaviour(LinkBehaviour.TYPE).setFrequency(true, frequency);
            var wrench = AllItems.WRENCH.asStack();
            player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
            player.sneakClickEmpty(targeting(test, player, host, 0));
            var menu = player.opened;
            test.assertTrue(menu.channelSelection() == 0 && !menu.clickMenuButton(player, 5),
                    "Console menu starts unassigned and rejects invalid channel selection");
            menu.setCarried(frequency.copyWithCount(8));
            menu.clicked(SwitchMenu.FIRST_FREQUENCY_SLOT, 0, ClickType.PICKUP, player);
            test.assertTrue(menu.getCarried().getCount() == 8 && linkReceiver.getReceivedSignal() == 15,
                    "Console frequency is a ghost item and transmits via Create");
            test.assertTrue(menu.clickMenuButton(player, 1), "Active switch can be assigned to red");
            var cables = CableNetworks.get(level);
            var linked = cables.read(peer);
            test.assertTrue(linked.signal(ControlChannel.RED) == 15 && linked.signal(ControlChannel.GREEN) == 0
                            && cables.read(other).signal(ControlChannel.RED) == 0,
                    "Same-facing lateral consoles share isolated channels, unlike a mismatched neighbor");

            player.sneakClickEmpty(targeting(test, player, host, 1));
            test.assertTrue(player.opened.clickMenuButton(player, 3), "Configure only the second switch for green");
            player.click(ItemStack.EMPTY, targeting(test, player, host, 1));
            test.assertTrue(cables.read(peer).signal(ControlChannel.GREEN) == 15 && linkReceiver.getReceivedSignal() == 15,
                    "Cable-only button and dual-routed toggle operate independently");

            var data = host.saveWithoutMetadata(level.registryAccess());
            var state = host.getBlockState();
            level.removeBlockEntity(pos);
            var restored = new SwitchContainerBlockEntity(pos, state);
            restored.loadWithComponents(data, level.registryAccess());
            level.setBlockEntity(restored);
            test.runAfterDelay(2, () -> {
                test.assertTrue(restored.instance(0).configuration.channel() == ControlChannel.RED
                                && linkReceiver.getReceivedSignal() == 15
                                && cables.read(peer).signal(ControlChannel.GREEN) == 15,
                        "Reload restores both cable assignments, button state and wireless output");
                player.click(wrench, consoleBodyHit(test, player, restored));
                test.assertTrue(level.getBlockState(pos).getValue(ControlConsoleBlock.FACING) == Direction.EAST
                                && cables.read(peer).signal(ControlChannel.RED) == 0,
                        "Wrench rotation moves the switches and breaks the straight connection");
                targeting(test, player, restored, 0);
            });
            test.runAfterDelay(21, () -> {
                test.assertTrue(restored.cableSignal(ControlChannel.GREEN) == 0 && restored.vanillaSignal() == 0,
                        "Button expiry withdraws its channel while the console remains a non-vanilla source");
                int count = player.getInventory().countItem(ModItems.TOGGLE_SWITCH.get());
                player.setShiftKeyDown(true);
                player.click(wrench, consoleBodyHit(test, player, restored));
                test.assertTrue(level.getBlockState(pos).isAir() && linkReceiver.getReceivedSignal() == 0
                                && player.getInventory().countItem(ModItems.TOGGLE_SWITCH.get()) == count + 1,
                        "Wrench removal of the populated body cleans up the network and returns its switches");
                test.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void pushButtonCanBeDyedInTheCraftingGrid(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var component = ModDataComponents.PUSH_BUTTON_COLOR.get();
        var source = new ItemStack(ModItems.PUSH_BUTTON.get(), 8);
        source.set(component, DyeColor.PINK);
        PushButtonDyeRecipe recipe = null;
        ItemStack blue = ItemStack.EMPTY;
        for (DyeColor color : DyeColor.values()) {
            var dye = new ItemStack(DyeItem.byColor(color));
            var input = CraftingInput.of(2, 2, List.of(dye, ItemStack.EMPTY, ItemStack.EMPTY, source));
            var found = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            test.assertTrue(found.isPresent() && found.get().value() instanceof PushButtonDyeRecipe,
                    "The loaded shapeless recipe accepts " + color);
            recipe = (PushButtonDyeRecipe) found.get().value();
            var result = recipe.assemble(input, level.registryAccess());
            test.assertTrue(result.is(ModItems.PUSH_BUTTON.get()) && result.getCount() == 1
                            && result.getOrDefault(component, DyeColor.GREEN) == color
                            && result.getDescriptionId().equals(source.getDescriptionId()),
                    "Crafting changes only the colour and returns one Push Button");
            if (color == DyeColor.GREEN) test.assertTrue(!result.has(component), "Green stacks with plain buttons");
            if (color == DyeColor.BLUE) blue = result;
        }
        test.assertTrue(source.getCount() == 8 && source.get(component) == DyeColor.PINK,
                "Assembling the output does not modify the input stack");
        test.assertTrue(!recipe.matches(CraftingInput.of(2, 2,
                        List.of(source, new ItemStack(Items.RED_DYE), new ItemStack(Items.BLUE_DYE), ItemStack.EMPTY)), level)
                        && !recipe.matches(CraftingInput.of(2, 1, List.of(source, new ItemStack(Items.STONE))), level),
                "The button requires exactly one dye and no extra ingredients");
        var support = test.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        test.assertTrue(player.click(blue, placement(support, SwitchMount.TOP, 0)).consumesAction(),
                "A crafted button places through the ordinary item interaction");
        var host = host(test, support.above());
        player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
        test.assertTrue(host.instance(0).color == DyeColor.BLUE && host.instance(0).signal == 15
                        && host.instance(0).nextTick == level.getGameTime() + 20,
                "The placed result remains blue and behaves like a normal Push Button");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void pushButtonDyeIsVisualAndSurvivesRemoval(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var pos = floorMount(test, player, SwitchType.PUSH_BUTTON, SwitchType.PUSH_BUTTON);
        var host = host(test, pos);
        var button = host.instance(0);
        test.assertTrue(button.color == DyeColor.GREEN, "Plain buttons are green");
        player.click(ItemStack.EMPTY, targeting(test, player, host, 0));
        long deadline = button.nextTick;
        for (DyeColor color : DyeColor.values()) {
            var dye = new ItemStack(DyeItem.byColor(color), 2);
            test.assertTrue(player.click(dye, targeting(test, player, host, 0)).consumesAction()
                            && dye.getCount() == 1 && button.color == color,
                    "Each vanilla dye recolours the targeted cap");
        }
        var black = new ItemStack(DyeItem.byColor(DyeColor.BLACK));
        player.click(black, targeting(test, player, host, 0));
        test.assertTrue(black.getCount() == 1 && button.nextTick == deadline && button.signal == 15
                        && host.instance(1).color == DyeColor.GREEN,
                "Reapplying the same colour consumes no dye and dyeing leaves timing and adjacent slots alone");
        var saved = SwitchInstance.load(button.save(level.registryAccess()), level.registryAccess(), host.mount(), false);
        var colorComponent = ModDataComponents.PUSH_BUTTON_COLOR.get();
        test.assertTrue(saved.color == DyeColor.BLACK && saved.nextTick == deadline,
                "Colour and active state survive serialization");
        var hit = targeting(test, player, host, 0);
        var picked = host.getBlockState().getCloneItemStack(hit, level, pos, player);
        test.assertTrue(picked.get(colorComponent) == DyeColor.BLACK
                        && Block.getDrops(host.getBlockState(), level, pos, host).getFirst().get(colorComponent) == DyeColor.BLACK,
                "Pick block and normal drops preserve the cap colour");
        player.setShiftKeyDown(true);
        player.click(AllItems.WRENCH.asStack(), hit);
        player.setShiftKeyDown(false);
        var removed = player.getInventory().items.stream()
                .filter(stack -> stack.is(ModItems.PUSH_BUTTON.get()) && stack.get(colorComponent) == DyeColor.BLACK)
                .findFirst().orElse(ItemStack.EMPTY);
        test.assertTrue(!removed.isEmpty() && player.click(removed, placement(pos.below(), SwitchMount.TOP, 0)).consumesAction()
                        && host.instance(0).color == DyeColor.BLACK && host.instance(0).signal == 0,
                "The wrench returns a coloured button that can be placed again normally");
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void togglesShareAnOffDirectionAcrossSlots(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var support = test.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        for (Direction face : SwitchMount.FACES) {
            var mount = SwitchMount.of(face);
            var pos = support.relative(face);
            Direction playerFacing = face == Direction.DOWN ? Direction.EAST : Direction.SOUTH;
            player.setYRot(playerFacing.toYRot());
            Vec3 expected = Vec3.atLowerCornerOf((face.getAxis().isHorizontal()
                    ? Direction.DOWN : playerFacing.getOpposite()).getNormal());
            Vec3 eye = Vec3.atCenterOf(pos).add(1, 1, 1);
            for (int slot = 0; slot < SwitchMount.SLOT_COUNT; slot++) {
                var hit = placement(support, mount, slot);
                player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
                var stack = new ItemStack(ModItems.TOGGLE_SWITCH.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                test.assertTrue(player.gameMode.useItemOn(player, level, stack, InteractionHand.MAIN_HAND, hit)
                        .consumesAction(), "Place a toggle on " + face);
                var instance = host(test, pos).instance(slot);
                var leverDirection = mount.transform(slot, instance.turn, .5, 0, 1)
                        .subtract(mount.transform(slot, .5, 0, .5));
                test.assertTrue(instance.signal == 0 && leverDirection.dot(expected) > .49,
                        "Each wall toggle leans down, and floor and ceiling toggles follow placement facing");
                var saved = instance.save(level.registryAccess());
                if (face.getAxis().isHorizontal()) saved.putInt("Turn", 1);
                var restored = SwitchInstance.load(saved, level.registryAccess(), mount, false);
                test.assertTrue(restored.turn == instance.turn, "Old sideways wall turns are reset on load");
                targeting(test, player, host(test, pos), slot);
            }
            level.removeBlock(pos, false);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void clipboardTargetsOneSwitchAndPreservesAnActivePulse(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var support = test.absolutePos(new BlockPos(2, 2, 2));
        var desk = support.above().east(2);
        var surface = floorMount(test, player, SwitchType.TOGGLE_SWITCH, SwitchType.PUSH_BUTTON);
        placeConsole(test, player, desk, Direction.NORTH);
        var console = host(test, desk);
        test.assertTrue(console.add(0, SwitchType.PUSH_BUTTON, 0, DyeColor.GREEN)
                        && console.add(1, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN), "Populate two console slots");
        var floor = host(test, surface);
        var clipboard = AllBlocks.CLIPBOARD.asStack();
        var first = new ItemStack(Items.GOLD_NUGGET);
        var second = new ItemStack(Items.LAPIS_LAZULI);
        console.setFrequency(1, 0, first);
        console.setFrequency(1, 1, second);
        console.setChannel(1, ControlChannel.BLUE);
        var receiver = receiver(test, surface.south(2));
        test.runAfterDelay(5, () -> {
            var link = receiver.getBehaviour(LinkBehaviour.TYPE);
            link.setFrequency(true, first);
            link.setFrequency(false, second);
            player.click(clipboard, targeting(test, player, console, 1));
            var content = clipboard.get(AllDataComponents.CLIPBOARD_CONTENT);
            var copied = content.copiedValues().orElseThrow().copy();
            var settings = copied.getCompound(CreateIndustrialDetails.MOD_ID + ":switch");
            test.assertTrue(settings.getString("Type").equals(SwitchType.TOGGLE_SWITCH.id())
                            && !settings.contains("Signal") && !settings.contains("NextTick") && !settings.contains("Turn")
                            && console.instance(1).signal == 0,
                    "Native Clipboard stores only the targeted switch's settings and does not operate it");
            // No current switch type accepts arbitrary private settings from a clipboard.
            var foreign = new CompoundTag();
            foreign.putInt("Foreign", 1);
            settings.put("Settings", foreign);
            clipboard.set(AllDataComponents.CLIPBOARD_CONTENT, content.setCopiedValues(copied));
            player.click(ItemStack.EMPTY, targeting(test, player, floor, 1));
            var pulse = floor.instance(1);
            long deadline = pulse.nextTick;
            test.assertTrue(level.getDirectSignalTo(surface.below()) == 15, "The unconfigured button initially powers vanilla");
            test.assertTrue(pasteClipboard(player, clipboard, targeting(test, player, floor, 1)),
                    "Left-click resolves the individual Push Button on the floor");
            test.assertTrue(pulse.type == SwitchType.PUSH_BUTTON && pulse.nextTick == deadline && pulse.signal == 15
                            && pulse.configuration.first().is(first.getItem()) && pulse.configuration.second().is(second.getItem())
                            && pulse.configuration.channel() == null && pulse.configuration.settings().isEmpty()
                            && !floor.instance(0).configuration.wireless(),
                    "Common settings cross switch types, while the pulse, neighboring slot and surface restrictions are preserved");
            test.assertTrue(level.getDirectSignalTo(surface.below()) == 0 && receiver.getReceivedSignal() == 15,
                    "Pasting withdraws the previous vanilla output and immediately publishes the active wireless pulse");

            console.operate(1, player);
            var cables = CableNetworks.get(level);
            test.assertTrue(cables.read(desk).signal(ControlChannel.BLUE) == 15, "The console toggle initially powers its channel");
            floor.setFrequency(1, 1, ItemStack.EMPTY);
            player.click(clipboard, targeting(test, player, floor, 1));
            test.assertTrue(pasteClipboard(player, clipboard, targeting(test, player, console, 1))
                            && console.instance(1).signal == 15
                            && console.instance(1).configuration.channel() == null
                            && cables.read(desk).signal(ControlChannel.BLUE) == 0 && receiver.getReceivedSignal() == 0,
                    "Pasting onto an active console clears prior cable and wireless routes without toggling the switch");
            test.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void clipboardReachesWallSwitchesAndBothCornerSlopes(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var middle = test.absolutePos(new BlockPos(2, 3, 2));
        var support = middle.offset(2, 0, 2);
        var wallMount = SwitchMount.of(Direction.NORTH);
        level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        test.assertTrue(player.click(new ItemStack(ModItems.PUSH_BUTTON.get()), placement(support, wallMount, 2))
                .consumesAction(), "Mount the source button on a wall");
        var wall = host(test, support.north());
        var clipboard = AllBlocks.CLIPBOARD.asStack();
        var frequency = new ItemStack(Items.EMERALD);
        wall.setFrequency(2, 0, frequency);
        for (Direction branch : List.of(Direction.NORTH, Direction.SOUTH)) {
            var turned = middle.relative(branch);
            var arm = middle.relative(branch == Direction.NORTH ? Direction.WEST : Direction.EAST);
            placeConsole(test, player, middle, Direction.NORTH);
            placeConsole(test, player, turned, Direction.WEST);
            placeConsole(test, player, arm, Direction.NORTH);
            var console = host(test, middle);
            console.add(0, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN);
            console.add(1, SwitchType.PUSH_BUTTON, 0, DyeColor.RED);
            wall.setFrequency(2, 0, frequency);
            player.click(clipboard, targeting(test, player, wall, 2));
            for (int slot = 0; slot < 2; slot++) {
                test.assertTrue(pasteClipboard(player, clipboard, targeting(test, player, console, slot))
                                && console.instance(slot).configuration.first().is(Items.EMERALD)
                                && console.instance(slot).signal == 0,
                        "Paste to each sloped face of the corner does not activate the switch");
            }
            console.setChannel(1, ControlChannel.GREEN);
            var quartz = new ItemStack(Items.QUARTZ);
            console.setFrequency(1, 1, quartz);
            player.click(clipboard, targeting(test, player, console, 1));
            test.assertTrue(pasteClipboard(player, clipboard, targeting(test, player, wall, 2))
                            && wall.instance(2).configuration.second().is(Items.QUARTZ)
                            && wall.instance(2).configuration.channel() == null && wall.instance(2).color == DyeColor.GREEN
                            && console.instance(1).configuration.channel() == ControlChannel.GREEN,
                    "Corner settings paste to a wall without its channel or physical colour");
            level.removeBlock(turned, false);
            level.removeBlock(arm, false);
            level.removeBlock(middle, false);
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void wrenchIsolationSplitsConsoleDiagnosticsAndSurvivesReload(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var west = test.absolutePos(new BlockPos(1, 3, 2));
        var center = west.east();
        var east = center.east();
        for (BlockPos pos : List.of(west, center, east)) placeConsole(test, player, pos, Direction.NORTH);
        var left = host(test, west);
        var middle = host(test, center);
        var right = host(test, east);
        left.add(0, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN);
        left.add(1, SwitchType.PUSH_BUTTON, 0, DyeColor.GREEN);
        middle.add(0, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN);
        right.add(0, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN);
        left.setChannel(0, ControlChannel.RED);
        middle.setChannel(0, ControlChannel.RED);
        right.setChannel(0, ControlChannel.BLUE);
        test.runAfterDelay(5, () -> {
            var cables = CableNetworks.get(level);
            left.instance(0).signal = 7;
            left.setChannel(0, ControlChannel.GREEN);
            left.setChannel(0, ControlChannel.RED);
            middle.operate(0, player);
            right.operate(0, player);
            cables.read(center);
            var view = new SwitchContainerBlockEntity(center, middle.getBlockState());
            view.loadWithComponents(middle.getUpdateTag(level.registryAccess()), level.registryAccess());
            test.assertTrue(view.installedControls() == 1 && view.resolvedSignal(ControlChannel.RED) == 15
                            && view.resolvedSignal(ControlChannel.BLUE) == 15 && view.resolvedSignal(ControlChannel.YELLOW) == 0
                            && view.resolvedSignal(ControlChannel.GREEN) == 0,
                    "The goggles snapshot shows all four resolved channels and only this console's occupancy");
            var cabinet = middle.getBlockState();
            var joint = new BlockHitResult(Vec3.atLowerCornerOf(center).add(.95, .25, 5.0 / 16),
                    Direction.NORTH, center, false);
            var wrench = AllItems.WRENCH.asStack();
            test.assertTrue(player.click(wrench, joint).consumesAction() && middle.getBlockState() == cabinet,
                    "Wrenching a lower joint isolates without rotating or changing the visual blockstate");
            test.assertTrue(middle.resolvedSignal(ControlChannel.BLUE) == 0 && right.resolvedSignal(ControlChannel.RED) == 0
                            && left.resolvedSignal(ControlChannel.RED) == 15 && right.resolvedSignal(ControlChannel.BLUE) == 15,
                    "Isolation updates cached diagnostics immediately in both directions");
            test.assertTrue(middle.getUpdateTag(level.registryAccess()).getByte("IsolatedDirections") == ConsoleIsolation.bit(Direction.EAST)
                            && right.getUpdateTag(level.registryAccess()).getByte("IsolatedDirections") == ConsoleIsolation.bit(Direction.WEST),
                    "Both ends report the same isolated joint in their own directions");
            cables.toggleConsoleIsolation(center, Direction.WEST);
            test.assertTrue(left.resolvedSignal(ControlChannel.RED) == 7
                            && cables.isolatedConsoleDirections(center) == (ConsoleIsolation.bit(Direction.EAST) | ConsoleIsolation.bit(Direction.WEST)),
                    "Each joint can be isolated independently and the local source remains");

            var saved = ConsoleIsolation.get(level).save(new CompoundTag(), level.registryAccess());
            var restored = ConsoleIsolation.load(saved, level.registryAccess());
            test.assertTrue(restored.isIsolated(east, Direction.WEST) && restored.isIsolated(center, Direction.WEST)
                            && !ConsoleIsolation.load(new CompoundTag(), level.registryAccess()).isIsolated(center, Direction.WEST),
                    "Saved edges survive reload and worlds without isolation data default to connected");
            var chunk = level.getChunkAt(center);
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.ChunkEvent.Unload(chunk));
            NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.level.ChunkEvent.Load(chunk, false));
            test.runAfterDelay(2, () -> {
                test.assertTrue(cables.read(center).signal(ControlChannel.BLUE) == 0
                                && cables.isolatedConsoleDirections(center) == (ConsoleIsolation.bit(Direction.EAST) | ConsoleIsolation.bit(Direction.WEST)),
                        "Chunk reload rebuilds the isolated graph");
                player.click(wrench, joint);
                test.assertTrue(middle.resolvedSignal(ControlChannel.BLUE) == 15 && right.resolvedSignal(ControlChannel.RED) == 15,
                        "Wrenching the same joint immediately reconnects only that edge");
                level.removeBlock(west, false);
                placeConsole(test, player, west, Direction.NORTH);
                test.assertTrue(cables.isolatedConsoleDirections(center) == 0
                                && cables.read(west).signal(ControlChannel.RED) == 15,
                        "Removing and replacing a console discards the old edge settings");
                test.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void isolatedJointKeepsTheAlternativeRouteAroundAConsoleLoop(GameTestHelper test) {
        var level = test.getLevel();
        var player = new SwitchPlayer(test);
        var a = test.absolutePos(new BlockPos(2, 3, 2));
        var b = a.east(2);
        var c = b.south(2);
        var d = a.south(2);
        placeConsole(test, player, a, Direction.SOUTH);
        placeConsole(test, player, b, Direction.WEST);
        placeConsole(test, player, c, Direction.NORTH);
        placeConsole(test, player, d, Direction.EAST);
        placeConsole(test, player, a.east(), Direction.SOUTH);
        placeConsole(test, player, b.south(), Direction.WEST);
        placeConsole(test, player, d.east(), Direction.NORTH);
        placeConsole(test, player, a.south(), Direction.EAST);
        var source = host(test, a);
        source.add(0, SwitchType.TOGGLE_SWITCH, 0, DyeColor.GREEN);
        source.setChannel(0, ControlChannel.YELLOW);
        source.operate(0, player);
        var cables = CableNetworks.get(level);
        test.assertTrue(cables.read(b).signal(ControlChannel.YELLOW) == 15, "Corner arms close the loop");
        var lowerEdge = consoleRay(test, player, a, new Vec3(.95, .125, .8125));
        test.assertTrue(lowerEdge.getType() == HitResult.Type.BLOCK
                        && player.click(AllItems.WRENCH.asStack(), lowerEdge).consumesAction()
                        && cables.isolatedConsoleDirections(a) == ConsoleIsolation.bit(Direction.EAST),
                "A wrench can isolate the lower edge of a populated corner");
        test.assertTrue(cables.read(b).signal(ControlChannel.YELLOW) == 15,
                "The other edges still provide an electrical path");
        cables.toggleConsoleIsolation(a, Direction.SOUTH);
        test.assertTrue(cables.read(b).signal(ControlChannel.YELLOW) == 0 && cables.read(a).signal(ControlChannel.YELLOW) == 15,
                "Cutting both edges isolates the source without changing the corner shape");
        test.succeed();
    }

    private static boolean pasteClipboard(SwitchPlayer player, ItemStack clipboard, BlockHitResult hit) {
        var side = hit.getDirection();
        var head = hit.getLocation().add(Vec3.atLowerCornerOf(side.getNormal()).scale(.7));
        player.setPos(head.x, head.y - player.getEyeHeight(), head.z);
        player.setXRot(side == Direction.UP ? 90 : side == Direction.DOWN ? -90 : 0);
        if (side.getAxis().isHorizontal()) player.setYRot(side.getOpposite().toYRot());
        player.setItemInHand(InteractionHand.MAIN_HAND, clipboard);
        return NeoForge.EVENT_BUS.post(new LeftClickBlock(player, hit.getBlockPos(), side, LeftClickBlock.Action.START)).isCanceled();
    }

    private static void placeConsole(GameTestHelper test, SwitchPlayer player, BlockPos pos, Direction facing) {
        test.getLevel().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        player.setYRot(facing.getOpposite().toYRot());
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        test.assertTrue(player.click(new ItemStack(ModBlocks.CONTROL_CONSOLE.get()), hit).consumesAction(), "Place a console");
    }

    private static BlockHitResult consoleRay(GameTestHelper test, SwitchPlayer player, BlockPos pos, Vec3 point) {
        Vec3 target = Vec3.atLowerCornerOf(pos).add(point);
        // A sloped-panel test should start above the panel but inside this block's cell.
        double eyeY = pos.getY() + (point.y < 1 ? Math.min(point.y + .4, .999) : point.y + .4);
        player.setPos(target.x, eyeY - player.getEyeHeight(), target.z);
        return test.getLevel().clip(new ClipContext(player.getEyePosition(), target.subtract(0, .4, 0),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    private static BlockHitResult consoleBodyHit(GameTestHelper test, SwitchPlayer player, SwitchContainerBlockEntity host) {
        Vec3 across = host.mount().transformVector(1, 0, 0);
        Vec3 point = new Vec3(.5, 1, .5).add(across.scale(.44));
        return consoleRay(test, player, host.getBlockPos(), point);
    }

    private static BlockHitResult placement(BlockPos support, SwitchMount mount, int slot) {
        var pos = support.relative(mount.face());
        var point = Vec3.atLowerCornerOf(pos).add(mount.transform(slot, .5, 0, .5));
        return new BlockHitResult(point, mount.face(), support, false);
    }

    private static BlockHitResult targeting(GameTestHelper test, SwitchPlayer player, SwitchContainerBlockEntity host, int slot) {
        var mount = host.mount();
        if (host.isConsoleMounted()) {
            var hit = consoleRay(test, player, host.getBlockPos(), mount.transform(slot, .5, 0, .5));
            int targeted = host.target(hit, player);
            test.assertTrue(hit.getType() == HitResult.Type.BLOCK
                            && hit.getBlockPos().equals(host.getBlockPos()) && targeted == slot
                            && host.selection(hit).isEmpty(),
                    "Console ray expected slot " + slot + " at " + host.getBlockPos() + " on " + host.getBlockState()
                            + ", got " + targeted + " from a " + hit.getType() + " hit at " + hit.getLocation()
                            + " on " + hit.getBlockPos());
            return hit;
        }
        var base = Vec3.atLowerCornerOf(host.getBlockPos()).add(mount.transform(slot, .5, 0, .5));
        var outward = mount.transformVector(0, 1, 0);
        var hit = test.getLevel().clip(new ClipContext(base.add(outward.scale(.4)), base.subtract(outward.scale(.01)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        test.assertTrue(hit.getBlockPos().equals(host.getBlockPos()) && host.target(hit, player) == slot,
                "Ray hits the actual geometry of slot " + slot);
        return hit;
    }

    private static SwitchContainerBlockEntity host(GameTestHelper test, BlockPos pos) {
        return (SwitchContainerBlockEntity) test.getLevel().getBlockEntity(pos);
    }

    private static RedstoneLinkBlockEntity receiver(GameTestHelper test, BlockPos pos) {
        var level = test.getLevel();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, AllBlocks.REDSTONE_LINK.getDefaultState()
                .setValue(RedstoneLinkBlock.FACING, Direction.UP).setValue(RedstoneLinkBlock.RECEIVER, true));
        var receiver = (RedstoneLinkBlockEntity) level.getBlockEntity(pos);
        // A receiver loaded directly in receiving mode installs its deferred LinkBehaviour from NBT.
        receiver.loadWithComponents(new CompoundTag(), level.registryAccess());
        return receiver;
    }

    private static final class SwitchPlayer extends FakePlayer {
        private SwitchMenu opened;

        SwitchPlayer(GameTestHelper test) {
            super(test.getLevel(), new GameProfile(UUID.randomUUID(), "switch-tests"));
            gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        }

        @Override
        public OptionalInt openMenu(MenuProvider provider) {
            opened = (SwitchMenu) provider.createMenu(1, getInventory(), this);
            return OptionalInt.of(1);
        }

        InteractionResult sneakClickEmpty(BlockHitResult hit) {
            setShiftKeyDown(true);
            var result = click(ItemStack.EMPTY, hit);
            setShiftKeyDown(false);
            return result;
        }

        InteractionResult click(ItemStack stack, BlockHitResult hit) {
            // Reserve hotbar slot zero for the held stack so returned items go into the rest of the inventory.
            getInventory().selected = 0;
            setItemInHand(InteractionHand.MAIN_HAND, stack);
            Vec3 point = hit.getLocation();
            if (level().getBlockState(hit.getBlockPos()).is(ModBlocks.CONTROL_CONSOLE.get())) {
                setPos(point.x, point.y + 1 - getEyeHeight(), point.z);
            } else {
                setPos(point.x + 1, point.y + 1 - getEyeHeight(), point.z + 1);
            }
            return gameMode.useItemOn(this, level(), stack, InteractionHand.MAIN_HAND, hit);
        }
    }
}
