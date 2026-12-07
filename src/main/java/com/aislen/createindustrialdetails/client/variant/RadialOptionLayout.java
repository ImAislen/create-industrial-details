package com.aislen.createindustrialdetails.client.variant;

import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class RadialOptionLayout {
    private static final int GAP = 3;
    private static final int PADDING = 2;
    private static final float[] TEXT_SCALES = {1, .95f, .9f, .85f, .8f};
    private static final int[] ICON_SIZES = {36, 32, 28, 24, 20, 16, 12, 8};
    private static final int MIN_COMFORTABLE_ICON = 20;

    private RadialOptionLayout() {}

    static Placement fit(Font font, Component label, float radius, int deadZone, double angle,
                         double sector, Locale locale, Language language) {
        var region = new Region(radius - 4, deadZone + PADDING, Math.cos(angle), Math.sin(angle),
                Math.sin(sector / 2 - .012), Math.cos(sector / 2 - .012), sector >= Math.PI * 2);
        var text = label.getString();
        var unwrapped = measure(font, language, List.of(text));
        var candidates = region.centres(radius);
        for (boolean natural : new boolean[]{true, false}) {
            for (boolean comfortable : new boolean[]{true, false}) {
                var placement = fitText(font, label, text, unwrapped, radius, locale, language, region, candidates,
                        comfortable, natural);
                if (placement != null) return placement;
            }
        }
        // Extremely narrow menus still expose the unabridged name in a tooltip.
        for (int icon : ICON_SIZES) {
            var placement = place(font, region, candidates, List.of(), icon, 1, Arrangement.ICON_ABOVE);
            if (placement != null) return placement;
        }
        return new Placement(0, 0, 0, 0, 0, 1, List.of());
    }

    private static Placement fitText(Font font, Component label, String text, List<Line> unwrapped, float radius,
                                     Locale locale, Language language, Region region, List<Centre> candidates,
                                     boolean comfortable, boolean natural) {
        for (float scale : TEXT_SCALES) {
            var choices = new ArrayList<List<Line>>();
            choices.add(unwrapped);
            // Narrow the font's wrapping width until the group fits inside its wedge.
            int start = Math.min(unwrapped.getFirst().width - 1, (int) (2 * radius / scale));
            for (int width = start; width >= 10; width -= 2) {
                List<Line> lines = natural ? wrap(font, language, locale, text, width)
                        : font.split(label, width).stream().map(line -> new Line(line, font.width(line))).toList();
                if (!lines.isEmpty() && lines.size() <= 6) choices.add(lines);
            }
            for (int icon : ICON_SIZES) {
                if ((icon >= MIN_COMFORTABLE_ICON) != comfortable) continue;
                for (var arrangement : Arrangement.values()) {
                    for (var lines : choices) {
                        var placement = place(font, region, candidates, lines, icon, scale, arrangement);
                        if (placement != null) return placement;
                    }
                }
            }
        }
        return null;
    }

    private static List<Line> wrap(Font font, Language language, Locale locale, String text, int width) {
        var breaks = BreakIterator.getLineInstance(locale);
        breaks.setText(text);
        var lines = new ArrayList<Line>();
        int start = breaks.first();
        int lastEnd = start;
        Line last = null;
        for (int end = breaks.next(); end != BreakIterator.DONE; end = breaks.next()) {
            String content = text.substring(start, end).strip();
            var next = measure(font, language, content);
            if (next.width > width) {
                if (last == null) return List.of(); // Try a wider column before splitting a word.
                lines.add(last);
                start = lastEnd;
                next = measure(font, language, text.substring(start, end).strip());
                if (next.width > width) return List.of();
            }
            last = next;
            lastEnd = end;
        }
        if (last != null) lines.add(last);
        return lines;
    }

    private static List<Line> measure(Font font, Language language, List<String> lines) {
        return lines.stream().map(line -> measure(font, language, line)).toList();
    }

    private static Line measure(Font font, Language language, String line) {
        var glyphs = language.getVisualOrder(FormattedText.of(line));
        return new Line(glyphs, font.width(glyphs));
    }

    private static Placement place(Font font, Region region, List<Centre> candidates, List<Line> lines,
                                   int icon, float scale, Arrangement arrangement) {
        float lineHeight = font.lineHeight * scale;
        float labelHeight = lineHeight * lines.size();
        float labelWidth = 0;
        for (var line : lines) labelWidth = Math.max(labelWidth, line.width * scale + 2);
        float gap = lines.isEmpty() ? 0 : GAP;
        boolean sideBySide = arrangement == Arrangement.ICON_LEFT || arrangement == Arrangement.ICON_RIGHT;
        float groupHeight = sideBySide ? Math.max(icon, labelHeight) : icon + gap + labelHeight;
        for (var centre : candidates) {
            float top = centre.y - groupHeight / 2;
            float iconX = centre.x;
            float labelX = centre.x;
            float iconTop = top;
            float labelTop = top + icon + gap;
            if (sideBySide) {
                int sign = arrangement == Arrangement.ICON_LEFT ? 1 : -1;
                iconX -= sign * (labelWidth + gap) / 2;
                labelX += sign * (icon + gap) / 2;
                iconTop = centre.y - icon / 2f;
                labelTop = centre.y - labelHeight / 2;
            } else if (arrangement == Arrangement.ICON_BELOW) {
                labelTop = top;
                iconTop = top + labelHeight + gap;
            }
            if (!region.contains(iconX, iconTop, icon, icon)) continue;
            boolean fits = true;
            for (int i = 0; i < lines.size(); i++) {
                // Include a pixel for the font shadow at the right and bottom of each line.
                if (!region.contains(labelX, labelTop + lineHeight * i, lines.get(i).width * scale + 2, lineHeight + 1)) {
                    fits = false;
                    break;
                }
            }
            if (fits) return new Placement(iconX, iconTop, icon, labelX, labelTop, scale, lines);
        }
        return null;
    }

    private record Region(double outer, double inner, double x, double y, double sin, double cos, boolean fullCircle) {
        List<Centre> centres(float radius) {
            var centres = new ArrayList<Centre>();
            double ideal = radius * .62;
            for (int forward = (int) inner; forward <= outer; forward += 2) {
                for (int sideways = -(int) (radius * .32); sideways <= radius * .32; sideways += 2) {
                    centres.add(new Centre((float) (forward * x - sideways * y), (float) (forward * y + sideways * x),
                            (forward - ideal) * (forward - ideal) + 1.5 * sideways * sideways));
                }
            }
            centres.sort(java.util.Comparator.comparingDouble(Centre::distance));
            return centres;
        }

        boolean contains(float centreX, float top, float width, float height) {
            double left = centreX - width / 2;
            double right = centreX + width / 2;
            double bottom = top + height;
            double nearX = Math.max(0, Math.max(left, -right));
            double nearY = Math.max(0, Math.max(top, -bottom));
            return nearX * nearX + nearY * nearY >= inner * inner
                    && corner(left, top) && corner(right, top) && corner(left, bottom) && corner(right, bottom);
        }

        private boolean corner(double px, double py) {
            if (px * px + py * py > outer * outer) return false;
            double forward = x * px + y * py;
            double sideways = x * py - y * px;
            // Signed distance to the nearer radial edge, in the wedge's local axes.
            return fullCircle || forward * sin - Math.abs(sideways) * cos >= PADDING;
        }
    }

    private record Centre(float x, float y, double distance) {}
    private enum Arrangement { ICON_ABOVE, ICON_BELOW, ICON_LEFT, ICON_RIGHT }
    record Line(FormattedCharSequence glyphs, int width) {}
    record Placement(float x, float iconTop, int iconSize, float labelX, float labelTop, float textScale, List<Line> lines) {}
}
