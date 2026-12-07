package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.*;

public final class SlidingRailAssembly {
    public static final int MAX_WIDTH = 6;
    static final int SINGLE_DURATION = 14;
    static final int TICKS_PER_EXTRA_COLUMN = 4;

    private SlidingRailAssembly() {}

    // Index zero is the authoritative rail. Each member retains the bounds and shared target
    // so its geometry still reconstructs when the authoritative rail's chunk is absent.
    record Membership(int index, int width, long id) {
        static final Membership SINGLE = new Membership(0, 1, 0);
    }

    public static Direction positive(StripCurtainBlockEntity curtain) {
        return axis(curtain.getBlockState()) == Direction.Axis.Z ? Direction.EAST : Direction.NORTH;
    }

    private static BlockPos first(StripCurtainBlockEntity curtain) {
        return curtain.getBlockPos().relative(positive(curtain).getOpposite(), curtain.assemblyIndex());
    }

    private static boolean loaded(BlockGetter level, BlockPos pos) {
        return !(level instanceof Level world) || world.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null;
    }

    private static StripCurtainBlockEntity railAt(BlockGetter level, StripCurtainBlockEntity reference, BlockPos pos) {
        if (!loaded(level, pos)) return null;
        var state = level.getBlockState(pos);
        if (!aligns(reference.getBlockState(), state) || !isUpper(state) || state.getValue(RAIL_STYLE) != CurtainRailStyle.SLIDING)
            return null;
        return level.getBlockEntity(pos) instanceof StripCurtainBlockEntity curtain ? curtain : null;
    }

    public static StripCurtainBlockEntity member(BlockGetter level, StripCurtainBlockEntity reference, int index) {
        var member = railAt(level, reference, reference.getBlockPos().relative(positive(reference), index - reference.assemblyIndex()));
        if (member == null) return null;
        var membership = member.membership();
        return membership.index() == index && membership.width() == reference.assemblyWidth()
                && membership.id() == reference.membership().id() ? member : null;
    }

    private static List<StripCurtainBlockEntity> complete(Level level, StripCurtainBlockEntity curtain) {
        var rails = new ArrayList<StripCurtainBlockEntity>(curtain.assemblyWidth());
        for (int i = 0; i < curtain.assemblyWidth(); i++) {
            var rail = member(level, curtain, i);
            if (rail == null) return List.of();
            rails.add(rail);
        }
        return rails;
    }

    static void initialize(Level level, StripCurtainBlockEntity curtain) {
        if (curtain.hasMembership()) {
            repair(level, curtain);
            return;
        }
        var pos = curtain.getBlockPos();
        var along = positive(curtain);
        var left = railAt(level, curtain, pos.relative(along.getOpposite()));
        var right = railAt(level, curtain, pos.relative(along));
        var before = left == null ? List.<StripCurtainBlockEntity>of() : complete(level, left);
        var after = right == null ? List.<StripCurtainBlockEntity>of() : complete(level, right);
        if (left != null && before.isEmpty() || right != null && after.isEmpty()
                || before.size() + 1 + after.size() > MAX_WIDTH) {
            before = List.of();
            after = List.of();
        }
        var joined = new ArrayList<StripCurtainBlockEntity>(before.size() + 1 + after.size());
        joined.addAll(before);
        joined.add(curtain);
        joined.addAll(after);
        if (joined.size() == 1) {
            // Preserve the open state of pre-assembly single-column saves.
            curtain.updateAssembly(new Membership(0, 1, level.random.nextLong()), curtain.slideState(), false);
        } else {
            var previousController = before.isEmpty() ? after.getFirst() : before.getFirst();
            assign(level, joined, level.random.nextLong(), previousController.slideState());
        }
        powerChanged(level, curtain);
    }

    private static void assign(Level level, List<StripCurtainBlockEntity> group, long id, StripCurtainBlockEntity.SlideState previous) {
        if (group.isEmpty()) return;
        int oldInput = group.stream().mapToInt(rail -> rail.slideState().input()).max().orElse(0);
        var state = previous.receiving(input(level, group, oldInput));
        for (int i = 0; i < group.size(); i++)
            group.get(i).updateAssembly(new Membership(i, group.size(), id), state, false);
    }

    static void detach(Level level, StripCurtainBlockEntity oldRail) {
        if (oldRail.assemblyWidth() == 1) return;
        split(level, oldRail, 0, oldRail.assemblyIndex());
        split(level, oldRail, oldRail.assemblyIndex() + 1, oldRail.assemblyWidth());
    }

    private static void split(Level level, StripCurtainBlockEntity oldRail, int start, int end) {
        if (start == end) return;
        var members = new ArrayList<StripCurtainBlockEntity>(end - start);
        for (int i = start; i < end; i++) {
            var member = member(level, oldRail, i);
            if (member == null) return; // The saved bounds are repaired once those chunks are available.
            members.add(member);
        }
        assign(level, members, oldRail.membership().id(), oldRail.slideState());
    }

    private static void repair(Level level, StripCurtainBlockEntity curtain) {
        if (curtain.assemblyWidth() == 1) return;
        var first = first(curtain);
        var along = positive(curtain);
        var slots = new StripCurtainBlockEntity[curtain.assemblyWidth()];
        for (int i = 0; i < slots.length; i++) {
            var pos = first.relative(along, i);
            if (!loaded(level, pos)) return;
            var rail = railAt(level, curtain, pos);
            if (rail != null && rail.membership().id() == curtain.membership().id()) slots[i] = rail;
        }
        int left = curtain.assemblyIndex();
        int right = left;
        while (left > 0 && slots[left - 1] != null) left--;
        while (right + 1 < slots.length && slots[right + 1] != null) right++;
        if (left == 0 && right == slots.length - 1) return;
        var group = new ArrayList<StripCurtainBlockEntity>(right - left + 1);
        for (int i = left; i <= right; i++) group.add(slots[i]);
        assign(level, group, curtain.membership().id(), curtain.slideState());
    }

    private static int input(Level level, List<StripCurtainBlockEntity> group, int previous) {
        boolean unresolved = false;
        int strength = 0;
        for (var rail : group) {
            var pos = rail.getBlockPos();
            if (!signalAreaLoaded(level, pos)) {
                unresolved = true;
                continue;
            }
            strength = Math.max(strength, level.getBestNeighborSignal(pos));
            if (strength == 15) return strength;
        }
        return unresolved ? Math.max(strength, previous) : strength;
    }

    private static boolean signalAreaLoaded(Level level, BlockPos pos) {
        // Weak power can inspect a powered conductor's own neighbours, two blocks from the rail.
        for (int x = (pos.getX() - 2) >> 4; x <= (pos.getX() + 2) >> 4; x++) {
            for (int z = (pos.getZ() - 2) >> 4; z <= (pos.getZ() + 2) >> 4; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) return false;
            }
        }
        return true;
    }

    static void powerChanged(Level level, StripCurtainBlockEntity curtain) {
        if (!curtain.hasMembership()) return;
        var group = complete(level, curtain);
        if (group.isEmpty()) return;
        var old = group.getFirst().slideState();
        int strength = input(level, group, old.input());
        if (strength != old.input()) update(group, old.receiving(strength));
    }

    static boolean toggle(Level level, StripCurtainBlockEntity curtain) {
        initialize(level, curtain);
        powerChanged(level, curtain);
        var group = complete(level, curtain);
        if (group.isEmpty()) return false;
        var old = group.getFirst().slideState();
        if (old.powered()) return false;
        update(group, new StripCurtainBlockEntity.SlideState(old.open() ? 0 : 15, old.direction(), old.analogue(), 0));
        return true;
    }

    static boolean setDirection(Level level, StripCurtainBlockEntity curtain, boolean right) {
        return configure(level, curtain, right ? CurtainCollection.RIGHT : CurtainCollection.LEFT, curtain.slideState().analogue());
    }

    static boolean configure(Level level, StripCurtainBlockEntity curtain, CurtainCollection direction, boolean analogue) {
        initialize(level, curtain);
        var group = complete(level, curtain);
        if (group.isEmpty()) return false;
        var old = group.getFirst().slideState();
        if (old.direction() == direction && old.analogue() == analogue) return false;
        var configured = new StripCurtainBlockEntity.SlideState(old.progress(), direction, analogue, old.input());
        update(group, old.powered() ? configured.receiving(old.input()) : configured);
        return true;
    }

    static boolean canConfigure(Level level, StripCurtainBlockEntity curtain) {
        return !curtain.hasMembership() || !complete(level, curtain).isEmpty();
    }

    private static void update(List<StripCurtainBlockEntity> group, StripCurtainBlockEntity.SlideState state) {
        for (var rail : group) rail.updateAssembly(rail.membership(), state, true);
    }
}
