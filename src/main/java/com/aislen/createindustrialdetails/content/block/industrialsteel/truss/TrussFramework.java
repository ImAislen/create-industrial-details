package com.aislen.createindustrialdetails.content.block.industrialsteel.truss;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.truss.TrussHousing.faceBit;

/** The original two-pixel rails, divided at the one-pixel cuts used for shared edges. */
public final class TrussFramework {
    public static final int CENTER = 2;
    public static final int LAST = 4;
    private static final int[] PIXELS = {0, 1, 2, 14, 15, 16};

    private TrussFramework() {}

    public static int boundary(int index) {
        return PIXELS[index];
    }

    static boolean hitsFrame(Vec3 start, Vec3 end, int connected, Vec3 before) {
        double limit = start.distanceToSqr(before);
        for (RailCell rail : Targeting.CELLS) {
            if (!rail.cell.occupied(connected)) continue;
            var hit = rail.bounds.clip(start, end);
            if (hit.isPresent() && start.distanceToSqr(hit.get()) <= limit) return true;
        }
        return false;
    }

    private record RailCell(Cell cell, AABB bounds) {}

    // Created on the first wrench hit, independently of the baked meshes.
    private static final class Targeting {
        private static final List<RailCell> CELLS = buildCells();

        private static List<RailCell> buildCells() {
            var cells = new ArrayList<RailCell>();
            for (int x = 0; x <= LAST; x++) {
                for (int y = 0; y <= LAST; y++) {
                    for (int z = 0; z <= LAST; z++) {
                        var cell = new Cell(x, y, z);
                        if (!cell.occupied(0)) continue;
                        cells.add(new RailCell(cell, new AABB(boundary(x) / 16.0, boundary(y) / 16.0, boundary(z) / 16.0,
                                boundary(x + 1) / 16.0, boundary(y + 1) / 16.0, boundary(z + 1) / 16.0)));
                    }
                }
            }
            return List.copyOf(cells);
        }
    }

    public record Cell(int x, int y, int z) {
        public int along(Direction.Axis axis) {
            return axis.choose(x, y, z);
        }

        public Cell relative(Direction face) {
            return new Cell(x + face.getStepX(), y + face.getStepY(), z + face.getStepZ());
        }

        public boolean outside() {
            return x < 0 || y < 0 || z < 0 || x > LAST || y > LAST || z > LAST;
        }

        public Cell across(Direction face) {
            return new Cell(x - LAST * face.getStepX(), y - LAST * face.getStepY(), z - LAST * face.getStepZ());
        }

        public boolean occupied(int connected) {
            if (outside()) return false;
            // A corner keeps the union of the three rails that meet there.
            return railBand(x, Direction.WEST, Direction.EAST, connected)
                    + railBand(y, Direction.DOWN, Direction.UP, connected)
                    + railBand(z, Direction.NORTH, Direction.SOUTH, connected) >= 2;
        }

        private static int railBand(int index, Direction low, Direction high, int connected) {
            return switch (index) {
                case 0, LAST -> 1;
                case 1 -> (connected & faceBit(low)) == 0 ? 1 : 0;
                case 3 -> (connected & faceBit(high)) == 0 ? 1 : 0;
                default -> 0;
            };
        }
    }
}
