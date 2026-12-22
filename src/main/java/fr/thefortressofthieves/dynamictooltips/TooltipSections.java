package fr.thefortressofthieves.dynamictooltips;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;

/** Pure parsing/filtering: never writes to the item or to the source list. */
final class TooltipSections {
    enum Mode { DEFAULT, SHIFT, CTRL, ALT, TAB }
    private record Marker(Mode mode, boolean start) {}
    private record Line<T>(T value, Mode section) {}

    private static Marker marker(String value) {
        if (value == null || !value.startsWith("[[TFOT:")) return null;
        for (Mode mode : Mode.values()) {
            String prefix = "[[TFOT:" + mode.name() + ":";
            if (value.equals(prefix + "START]]")) return new Marker(mode, true);
            if (value.equals(prefix + "END]]")) return new Marker(mode, false);
        }
        return null;
    }

    /**
     * Keys are ordered by press time. Invalid/nested/mismatched syntax fails open:
     * all content is visible, but recognized control markers remain hidden.
     */
    static <T> List<T> filter(List<T> input, Function<T, String> text, List<Mode> pressed) {
        if (input.isEmpty()) return input;
        boolean found = false;
        // Avoid allocating a replacement list for regular items.
        for (T line : input) {
            if (marker(text.apply(line)) != null) {
                found = true;
                break;
            }
        }
        if (!found) return input;

        List<Line<T>> parsed = new ArrayList<>(input.size());
        EnumSet<Mode> sections = EnumSet.noneOf(Mode.class);
        Mode section = null;
        boolean invalid = false;
        for (T line : input) {
            Marker token = marker(text.apply(line));
            if (token == null) {
                parsed.add(new Line<>(line, section));
            } else if (token.start()) {
                if (section != null) invalid = true;
                section = token.mode();
                sections.add(section);
            } else {
                if (section != token.mode()) invalid = true;
                section = null;
            }
        }
        if (section != null) invalid = true;
        Mode selected = Mode.DEFAULT;
        for (Mode key : pressed) {
            if (key != Mode.DEFAULT && sections.contains(key)) {
                selected = key;
                break;
            }
        }
        List<T> result = new ArrayList<>(parsed.size());
        for (Line<T> line : parsed) {
            if (invalid || line.section() == null || line.section() == selected) {
                result.add(line.value());
            }
        }
        return result;
    }

    private TooltipSections() {}
}
