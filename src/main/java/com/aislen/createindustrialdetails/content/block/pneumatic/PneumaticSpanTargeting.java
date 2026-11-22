package com.aislen.createindustrialdetails.content.block.pneumatic;

import com.aislen.createindustrialdetails.content.block.pneumatic.PneumaticNetwork.Span;
import com.simibubi.create.AllItems;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.function.Function;

public final class PneumaticSpanTargeting {
    private static final double HALF_WIDTH = PneumaticSpline.RADIUS + .025;
    private static final double BOUNDS_PADDING = .16;
    private static final Comparator<Span> ORDER = Comparator.comparing((Span span) -> span.from().pos())
            .thenComparing(span -> span.from().face()).thenComparing(span -> span.to().pos())
            .thenComparing(span -> span.to().face());

    private PneumaticSpanTargeting() {}

    public record Hit(Span span, Vec3 point) {}

    public static boolean canTarget(Player player) {
        return player.mayBuild() && !player.isSpectator()
                && (AllItems.WRENCH.isIn(player.getMainHandItem()) || AllItems.WRENCH.isIn(player.getOffhandItem()));
    }

    @Nullable
    public static Hit pick(Player player, @Nullable HitResult obstruction, Function<ChunkPos, Iterable<Span>> spansIn) {
        double reach = player.blockInteractionRange();
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getViewVector(1).scale(reach));
        // Use the same block-outline ray on both sides. The client can also give an entity priority.
        HitResult block = player.pick(reach, 1, false);
        if (block.getType() == HitResult.Type.BLOCK) end = block.getLocation();
        if (obstruction != null && obstruction.getType() == HitResult.Type.ENTITY
                && start.distanceToSqr(obstruction.getLocation()) < start.distanceToSqr(end))
            end = obstruction.getLocation();
        return trace(start, end, spansIn);
    }

    @Nullable
    static Hit trace(Vec3 start, Vec3 end, Function<ChunkPos, Iterable<Span>> spansIn) {
        if (start.distanceToSqr(end) < 1e-10) return null;
        var rayBounds = new AABB(start, end).inflate(BOUNDS_PADDING);
        int minX = SectionPos.blockToSectionCoord(rayBounds.minX);
        int maxX = SectionPos.blockToSectionCoord(rayBounds.maxX);
        int minZ = SectionPos.blockToSectionCoord(rayBounds.minZ);
        int maxZ = SectionPos.blockToSectionCoord(rayBounds.maxZ);
        var seen = new HashSet<Span>();
        Hit hit = null;
        double nearest = start.distanceToSqr(end);
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            for (Span span : spansIn.apply(new ChunkPos(x, z))) {
                if (!seen.add(span) || !rayBounds.intersects(span.curve().bounds)) continue;
                Vec3 point = clip(span.curve(), start, end, rayBounds);
                if (point == null) continue;
                double distance = start.distanceToSqr(point);
                if (distance < nearest - 1e-8 || Math.abs(distance - nearest) <= 1e-8
                        && hit != null && ORDER.compare(span, hit.span()) < 0) {
                    nearest = distance;
                    hit = new Hit(span, point);
                }
            }
        }
        return hit;
    }

    @Nullable
    private static Vec3 clip(PneumaticSpline curve, Vec3 start, Vec3 end, AABB rayBounds) {
        int sections = (int) Math.ceil(curve.length() * 4);
        Vec3 previous = curve.at(0);
        Vec3 nearest = null;
        for (int i = 1; i <= sections; i++) {
            Vec3 next = curve.at(curve.length() * i / sections);
            if (new AABB(previous, next).inflate(HALF_WIDTH * Math.sqrt(2)).intersects(rayBounds)) {
                Vec3 axis = next.subtract(previous);
                double length = axis.length();
                if (length > 1e-8) {
                    Vec3 along = axis.scale(1 / length);
                    Vec3 right = (Math.abs(along.y) > .9 ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0))
                            .cross(along).normalize();
                    Vec3 forward = right.cross(along);
                    Vec3 a = local(start.subtract(previous), right, along, forward);
                    Vec3 b = local(end.subtract(previous), right, along, forward);
                    var box = new AABB(-HALF_WIDTH, i == 1 ? 0 : -.025, -HALF_WIDTH,
                            HALF_WIDTH, length, HALF_WIDTH);
                    if (box.contains(a)) return start;
                    var entry = box.clip(a, b);
                    if (entry.isPresent()) {
                        Vec3 point = entry.get();
                        nearest = previous.add(right.scale(point.x)).add(along.scale(point.y)).add(forward.scale(point.z));
                        end = nearest;
                    }
                }
            }
            previous = next;
        }
        return nearest;
    }

    private static Vec3 local(Vec3 delta, Vec3 right, Vec3 along, Vec3 forward) {
        return new Vec3(delta.dot(right), delta.dot(along), delta.dot(forward));
    }
}
