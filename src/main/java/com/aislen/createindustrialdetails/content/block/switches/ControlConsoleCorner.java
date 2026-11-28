package com.aislen.createindustrialdetails.content.block.switches;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

final class ControlConsoleCorner {
    private static final Map<Direction, Map<StairsShape, ControlConsoleCorner>> CORNERS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var byShape = new EnumMap<StairsShape, ControlConsoleCorner>(StairsShape.class);
            for (StairsShape shape : StairsShape.values()) {
                if (shape != StairsShape.STRAIGHT) byShape.put(shape, new ControlConsoleCorner(facing, shape));
            }
            CORNERS.put(facing, byShape);
        }
    }

    final SwitchMount mount;
    final VoxelShape body;
    private final Direction facing;
    private final Direction other;
    private final boolean inner;
    private final SwitchMount primaryPlane;
    private final SwitchMount secondaryPlane;

    static ControlConsoleCorner of(Direction facing, StairsShape shape) {
        return CORNERS.get(facing).get(shape);
    }

    static boolean isInner(StairsShape shape) {
        return shape == StairsShape.INNER_LEFT || shape == StairsShape.INNER_RIGHT;
    }

    static Direction otherFacing(Direction primary, StairsShape shape) {
        return shape == StairsShape.INNER_LEFT || shape == StairsShape.OUTER_LEFT
                ? primary.getCounterClockWise() : primary.getClockWise();
    }

    private ControlConsoleCorner(Direction facing, StairsShape shape) {
        this.facing = facing;
        other = otherFacing(facing, shape);
        inner = isInner(shape);
        primaryPlane = plane(facing, other);
        secondaryPlane = plane(other, facing);
        mount = SwitchMount.corner(primaryPlane, secondaryPlane);
        body = Shapes.or(band(2, 0, 2), band(5, 2, 7), band(4, 7, 10.8575), band(14, 7, 16));
    }

    private SwitchMount plane(Direction face, Direction perpendicular) {
        var geometry = ControlConsoleGeometry.of(face);
        // Keep four slots on the two arms. The outer corner needs tighter spacing near its ends.
        double x = inner ? 2.25 : 14;
        if (perpendicular != face.getCounterClockWise()) x = 16 - x;
        double front = inner ? 6.8 : 6;
        double rear = inner ? 12.25 : 10.25;
        return new SwitchMount(face, geometry.mount.transformVector(1, 0, 0),
                geometry.mount.transformVector(0, 0, 1), geometry.mount.transformVector(0, 1, 0),
                geometry.panelPoint(x, (front + rear) / 2), 0, (rear - front) / 32, false);
    }

    int placementSlot(Vec3 hit, Vec3 eye) {
        Vec3 primary = project(hit, eye, facing, other);
        Vec3 secondary = project(hit, eye, other, facing);
        if (primary != null && (secondary == null || eye.distanceToSqr(primary) <= eye.distanceToSqr(secondary))) {
            return primaryPlane.slot(primary) & 2;
        }
        return secondary == null ? -1 : (secondaryPlane.slot(secondary) & 2) | 1;
    }

    private @org.jetbrains.annotations.Nullable Vec3 project(Vec3 hit, Vec3 eye, Direction face, Direction perpendicular) {
        Vec3 point = ControlConsoleGeometry.of(face).project(hit, eye);
        if (point == null || point.x < 0 || point.x > 1 || point.z < 0 || point.z > 1) return null;
        double distance = depth(point, face);
        double adjacentDistance = depth(point, perpendicular);
        if (distance < ControlConsoleGeometry.panelFront() || distance > 14
                || (inner ? distance < adjacentDistance : distance > adjacentDistance)) return null;
        return point;
    }

    private static double depth(Vec3 point, Direction face) {
        return switch (face) {
            case NORTH -> point.z * 16;
            case SOUTH -> (1 - point.z) * 16;
            case WEST -> point.x * 16;
            case EAST -> (1 - point.x) * 16;
            default -> throw new IllegalArgumentException("Expected a horizontal console facing");
        };
    }

    private VoxelShape band(double start, double bottom, double top) {
        return Shapes.join(arm(facing, start / 16, bottom / 16, top / 16),
                arm(other, start / 16, bottom / 16, top / 16), inner ? BooleanOp.OR : BooleanOp.AND);
    }

    private static VoxelShape arm(Direction face, double start, double bottom, double top) {
        return switch (face) {
            case NORTH -> Shapes.box(0, bottom, start, 1, top, 1);
            case SOUTH -> Shapes.box(0, bottom, 0, 1, top, 1 - start);
            case WEST -> Shapes.box(start, bottom, 0, 1, top, 1);
            case EAST -> Shapes.box(0, bottom, 0, 1 - start, top, 1);
            default -> throw new IllegalArgumentException("Expected a horizontal console facing");
        };
    }
}
