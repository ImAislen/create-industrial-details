package com.aislen.createindustrialdetails.content.block.industrialsteel.curtain;

import net.minecraft.util.Mth;

import static com.aislen.createindustrialdetails.content.block.industrialsteel.curtain.IndustrialStripCurtainBlock.STRIPS;

public final class CurtainStripGeometry {
    public static final double HALF_THICKNESS = .25 / 16;
    public static final double STANDARD_WIDTH = 3.88 / 16;
    // The C-channel leaves 1.36 pixels between its lips. Keep the .72-pixel carriers inside it.
    private static final double BUNDLE_DEPTH = .52 / 16;
    private static final Span[][] CLOSED = new Span[CurtainArrangement.values().length][STRIPS];
    private static final Span[][] COLLECTED = new Span[2][STRIPS];

    static {
        for (var arrangement : CurtainArrangement.values()) {
            for (int strip = 0; strip < STRIPS; strip++) {
                double middle = (strip + .5) / STRIPS;
                double radius = STANDARD_WIDTH * arrangement.width / 2;
                double depth = arrangement == CurtainArrangement.OVERLAPPING && strip % 2 == 1 ? .033 : 0;
                CLOSED[arrangement.ordinal()][strip] = new Span(Math.max(0, middle - radius),
                        Math.min(1, middle + radius), depth, HALF_THICKNESS);
            }
        }
        for (int strip = 0; strip < STRIPS; strip++) {
            double start = .025 + .019 * strip;
            COLLECTED[0][strip] = new Span(start, start + .188, .025 * strip, .18 / 16);
            COLLECTED[1][strip] = new Span(1 - start - .188, 1 - start, .025 * strip, .18 / 16);
        }
    }

    public static Span closed(CurtainArrangement arrangement, int strip) {
        return CLOSED[arrangement.ordinal()][strip];
    }

    public static Span collected(boolean right, int strip) {
        return COLLECTED[right ? 1 : 0][strip];
    }

    static Span collected(CurtainArrangement arrangement, boolean right, int column, int width, int strip, double plane) {
        return collected(arrangement, right ? CurtainCollection.RIGHT : CurtainCollection.LEFT, column, width, strip, plane);
    }

    static Span collected(CurtainArrangement arrangement, CurtainCollection direction, int column, int width, int strip, double plane) {
        if (width == 1 && direction != CurtainCollection.CENTRE)
            return collected(direction == CurtainCollection.RIGHT, strip);
        int rank = column * STRIPS + strip;
        int count = width * STRIPS;
        boolean right = direction == CurtainCollection.RIGHT;
        if (direction == CurtainCollection.CENTRE) {
            count /= 2;
            right = rank >= count;
            rank %= count;
        }
        var closed = closed(arrangement, strip);
        double center = .185 + .017 * rank;
        double radius = (closed.max() - closed.min()) * .5;
        double left = center - radius;
        double rightEdge = center + radius;
        double layerSpacing = BUNDLE_DEPTH / (count - 1);
        double trackCenter = (Math.min(Mth.floor(plane * 16), 14) + 1) / 16.0;
        double depth = trackCenter - plane - BUNDLE_DEPTH * .5 + rank * layerSpacing;
        if (plane > 15 / 16.0) depth = -depth;
        double halfThickness = layerSpacing * .38;
        return right ? new Span(width - rightEdge - column, width - left - column, depth, halfThickness)
                : new Span(left - column, rightEdge - column, depth, halfThickness);
    }

    public static double stripPlane(double plane, Span span) {
        // The final pixel's two-pixel mounting rail is shifted inwards.
        return plane + (plane > 15 / 16.0 ? -span.depth() : span.depth());
    }

    public record Span(double min, double max, double depth, double halfThickness) {
        public double center() { return (min + max) * .5; }

        public double overlap(double first, double last) {
            return Math.min(max, last) - Math.max(min, first);
        }

        public Span lerp(Span target, float progress) {
            if (progress == 0) return this;
            if (progress == 1) return target;
            return new Span(Mth.lerp(progress, min, target.min), Mth.lerp(progress, max, target.max),
                    Mth.lerp(progress, depth, target.depth), Mth.lerp(progress, halfThickness, target.halfThickness));
        }
    }
}
