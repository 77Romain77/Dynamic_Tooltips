package fr.thefortressofthieves.dynamictooltips;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Pure parsing/filtering: never writes to the item or to the source list. */
final class TooltipSections {
    enum Mode { DEFAULT, SHIFT, CTRL, ALT, TAB }
    static final String HIDE_CURIOS_SLOT = "[[TFOT:HIDE_CURIOS_SLOT]]";
    static final String DISABLE_AUTO_SCALE = "[[TFOT:DISABLE_AUTO_SCALE]]";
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
        return filter(input, text, pressed, line -> false);
    }

    static <T> List<T> filter(List<T> input, Function<T, String> text, List<Mode> pressed,
                              Predicate<T> isCuriosSlotLine) {
        if (input.isEmpty()) return input;
        boolean found = false;
        boolean hideCuriosSlot = false;
        // Global directives are recognized even inside a currently hidden section.
        for (T line : input) {
            String value = text.apply(line);
            if (HIDE_CURIOS_SLOT.equals(value)) {
                found = true;
                hideCuriosSlot = true;
                break;
            }
            if (!found && (DISABLE_AUTO_SCALE.equals(value) || marker(value) != null)) found = true;
        }
        // Avoid allocating a replacement list for regular items.
        if (!found) return input;

        List<Line<T>> parsed = new ArrayList<>(input.size());
        EnumSet<Mode> sections = EnumSet.noneOf(Mode.class);
        Mode section = null;
        boolean invalid = false;
        for (T line : input) {
            String value = text.apply(line);
            if (HIDE_CURIOS_SLOT.equals(value) || DISABLE_AUTO_SCALE.equals(value)
                    || (hideCuriosSlot && isCuriosSlotLine.test(line))) {
                continue;
            }
            Marker token = marker(value);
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
