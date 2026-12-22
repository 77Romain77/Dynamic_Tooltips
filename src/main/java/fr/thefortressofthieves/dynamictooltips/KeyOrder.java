package fr.thefortressofthieves.dynamictooltips;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import fr.thefortressofthieves.dynamictooltips.TooltipSections.Mode;

/** Retains observed press order until release; fallback order is deterministic. */
final class KeyOrder {
    private final List<Mode> order = new ArrayList<>(4);
    void update(EnumSet<Mode> down) {
        order.removeIf(key -> !down.contains(key));
        for (Mode key : down) {
            if (key != Mode.DEFAULT && !order.contains(key)) order.add(key);
        }
    }
    List<Mode> pressed() { return List.copyOf(order); }
    void clear() { order.clear(); }
}
