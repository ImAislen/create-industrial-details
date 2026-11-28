package com.aislen.createindustrialdetails.content.block.switches;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public final class SwitchMount {
    public static final int SLOT_COUNT = 4;
    public static final List<Direction> FACES = List.of(Direction.UP, Direction.NORTH, Direction.EAST,
            Direction.SOUTH, Direction.WEST, Direction.DOWN);
    static final SwitchMount TOP = surface(Direction.UP, Direction.EAST, Direction.SOUTH);
    private static final SwitchMount BOTTOM = surface(Direction.DOWN, Direction.EAST, Direction.NORTH);
    private static final SwitchMount NORTH = surface(Direction.NORTH, Direction.WEST, Direction.DOWN);
    private static final SwitchMount EAST = surface(Direction.EAST, Direction.NORTH, Direction.DOWN);
    private static final SwitchMount SOUTH = surface(Direction.SOUTH, Direction.EAST, Direction.DOWN);
    private static final SwitchMount WEST = surface(Direction.WEST, Direction.SOUTH, Direction.DOWN);

    private final Direction face;
    private final Vec3 across;
    private final Vec3 down;
    private final Vec3 normal;
    private final Vec3 center;
    private final double acrossSpacing;
    private final double downSpacing;
    private final boolean fixedOrientation;
    private final SwitchMount secondPlane;
    private final SlotGeometry[][][][] shapes = new SlotGeometry[SLOT_COUNT][SwitchType.values().length][][];

    record SlotGeometry(VoxelShape outline, List<AABB> hitBoxes) {}

    private static SwitchMount surface(Direction face, Direction across, Direction down) {
        Vec3 normal = vector(face);
        return new SwitchMount(face, vector(across), vector(down), normal,
                new Vec3(.5, .5, .5).subtract(normal.scale(.5)), .25, true);
    }

    private static Vec3 vector(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getNormal());
    }

    SwitchMount(Direction face, Vec3 across, Vec3 down, Vec3 normal, Vec3 center, double spacing, boolean buildShapes) {
        this(face, across, down, normal, center, spacing, spacing, buildShapes);
    }

    SwitchMount(Direction face, Vec3 across, Vec3 down, Vec3 normal, Vec3 center,
                double acrossSpacing, double downSpacing, boolean buildShapes) {
        this(face, across, down, normal, center, acrossSpacing, downSpacing, buildShapes, null);
    }

    private SwitchMount(Direction face, Vec3 across, Vec3 down, Vec3 normal, Vec3 center,
                        double acrossSpacing, double downSpacing, boolean buildShapes, SwitchMount secondPlane) {
        this.face = face;
        this.across = across;
        this.down = down;
        this.normal = normal;
        this.center = center;
        this.acrossSpacing = acrossSpacing;
        this.downSpacing = downSpacing;
        fixedOrientation = !buildShapes;
        this.secondPlane = secondPlane;
        if (!buildShapes) return;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            for (var type : SwitchType.values()) {
                int variants = type.modelVariants().size();
                var poses = new SlotGeometry[variants][];
                for (int variant = 0; variant < variants; variant++) {
                    poses[variant] = new SlotGeometry[rotationCount(type)];
                    for (int turn = 0; turn < poses[variant].length; turn++) {
                        VoxelShape outline = type.shape(this, slot, variant, turn);
                        poses[variant][turn] = new SlotGeometry(outline, outline.toAabbs().stream()
                                .map(box -> box.inflate(1e-5)).toList());
                    }
                }
                shapes[slot][type.ordinal()] = poses;
            }
        }
    }

    static SwitchMount corner(SwitchMount first, SwitchMount second) {
        return new SwitchMount(first.face, first.across, first.down, first.normal, first.center,
                first.acrossSpacing, first.downSpacing, false, second);
    }

    public static SwitchMount of(Direction face) {
        return switch (face) {
            case UP -> TOP;
            case DOWN -> BOTTOM;
            case NORTH -> NORTH;
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
        };
    }

    public Direction face() {
        return face;
    }

    int slot(Vec3 point) {
        Vec3 offset = point.subtract(center);
        return (offset.dot(across) >= 0 ? 1 : 0) + (offset.dot(down) >= 0 ? 2 : 0);
    }

    /** Maps the supplied floor model, centered at (8, 0, 8), into the mounted slot. */
    public Vec3 transform(int slot, double x, double y, double z) {
        return transform(slot, 0, x, y, z);
    }

    public Vec3 transform(int slot, int turn, double x, double y, double z) {
        if (secondPlane != null && (slot & 1) != 0) return secondPlane.transform(slot, turn, x, y, z);
        double u = x - .5;
        double v = z - .5;
        Vec3 rotated = switch (turn) {
            case 1 -> new Vec3(v, y, -u);
            case 2 -> new Vec3(-u, y, -v);
            case 3 -> new Vec3(-v, y, u);
            default -> new Vec3(u, y, v);
        };
        return center.add(transformVector(rotated.x + ((slot & 1) == 0 ? -acrossSpacing : acrossSpacing),
                y, rotated.z + ((slot & 2) == 0 ? -downSpacing : downSpacing)));
    }

    public Vec3 transformVector(double x, double y, double z) {
        return across.scale(x).add(normal.scale(y)).add(down.scale(z));
    }

    public int rotationCount(SwitchType type) {
        return !fixedOrientation && face.getAxis().isVertical() && type == SwitchType.TOGGLE_SWITCH ? 4 : 1;
    }

    int placementTurn(SwitchType type, Direction towardPlayer) {
        if (rotationCount(type) == 1) return 0;
        // Local +Z is the OFF direction. Use a heading independent of the clicked slot.
        Vec3 heading = vector(towardPlayer);
        double u = heading.dot(across);
        if (u != 0) return u > 0 ? 1 : 3;
        return heading.dot(down) < 0 ? 2 : 0;
    }

    SlotGeometry geometry(int slot, SwitchType type, int variant, int turn) {
        return shapes[slot][type.ordinal()][variant][turn];
    }

    VoxelShape box(int slot, int turn, double x0, double y0, double z0, double x1, double y1, double z1) {
        return bounds(transform(slot, turn, x0 / 16, y0 / 16, z0 / 16),
                transform(slot, turn, x1 / 16, y1 / 16, z1 / 16));
    }

    static VoxelShape bounds(Vec3 a, Vec3 b) {
        return Shapes.box(Math.min(a.x, b.x), Math.min(a.y, b.y), Math.min(a.z, b.z),
                Math.max(a.x, b.x), Math.max(a.y, b.y), Math.max(a.z, b.z));
    }

    VoxelShape union(VoxelShape... parts) {
        return Shapes.or(Shapes.empty(), parts);
    }
}
