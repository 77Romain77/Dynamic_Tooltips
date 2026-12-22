package fr.thefortressofthieves.dynamictooltips;

import static fr.thefortressofthieves.dynamictooltips.TooltipSections.Mode.*;
import java.util.EnumSet;
import java.util.List;

public final class TooltipSelfTest {
    private static String start(TooltipSections.Mode key) { return "[[TFOT:" + key + ":START]]"; }
    private static String end(TooltipSections.Mode key) { return "[[TFOT:" + key + ":END]]"; }
    private static void expect(List<String> source, List<TooltipSections.Mode> keys, String... expected) {
        List<String> actual = TooltipSections.filter(source, x -> x, keys);
        if (!actual.equals(List.of(expected))) throw new AssertionError("Expected " + List.of(expected) + "; got " + actual);
    }
    private static void expectSlot(List<String> source, List<TooltipSections.Mode> keys, String... expected) {
        List<String> actual = TooltipSections.filter(source, x -> x, keys, "native-slot"::equals);
        if (!actual.equals(List.of(expected))) throw new AssertionError("Expected " + List.of(expected) + "; got " + actual);
    }
    public static void main(String[] args) {
        var lore = List.of("name", start(DEFAULT), "hint", end(DEFAULT), "rarity",
                start(SHIFT), "spell", end(SHIFT), start(CTRL), "artifact", end(CTRL),
                start(ALT), "story", end(ALT), start(TAB), "stats", end(TAB),
                start(SHIFT), "spell2", end(SHIFT), "footer");
        expect(lore, List.of(), "name", "hint", "rarity", "footer");
        expect(lore, List.of(SHIFT), "name", "rarity", "spell", "spell2", "footer");
        expect(lore, List.of(CTRL), "name", "rarity", "artifact", "footer");
        expect(lore, List.of(ALT), "name", "rarity", "story", "footer");
        expect(lore, List.of(TAB), "name", "rarity", "stats", "footer");
        expect(lore, List.of(CTRL, SHIFT), "name", "rarity", "artifact", "footer");
        var partial = List.of("name", start(DEFAULT), "hint", end(DEFAULT), start(ALT), "story", end(ALT));
        expect(partial, List.of(SHIFT), "name", "hint");
        expect(partial, List.of(SHIFT, ALT), "name", "story");
        expect(List.of(start(SHIFT), "unclosed", "footer"), List.of(), "unclosed", "footer");
        expect(List.of(start(SHIFT), "one", end(CTRL), "two"), List.of(), "one", "two");
        expect(List.of(start(SHIFT), "one", start(ALT), "two", end(ALT), end(SHIFT)), List.of(), "one", "two");
        expect(List.of("a", "", start(ALT), "", "b", end(ALT), "", "c"), List.of(ALT), "a", "", "", "b", "", "c");
        var plain = List.of("ordinary", "tooltip");
        if (TooltipSections.filter(plain, x -> x, List.of()) != plain) throw new AssertionError("Ordinary tooltip changed");
        String hide = TooltipSections.HIDE_CURIOS_SLOT;
        expectSlot(List.of("name", "native-slot", "Slot: Artefact", "attributes"), List.of(),
                "name", "native-slot", "Slot: Artefact", "attributes");
        expectSlot(List.of("name", "native-slot", hide, "Slot: Artefact", "attributes"), List.of(),
                "name", "Slot: Artefact", "attributes");
        expectSlot(List.of("name", hide, "ordinary"), List.of(), "name", "ordinary");
        expectSlot(List.of("name", "native-slot", start(SHIFT), hide, "spell", end(SHIFT),
                start(DEFAULT), "hint", end(DEFAULT), "footer"), List.of(), "name", "hint", "footer");
        expectSlot(List.of("name", "native-slot", start(SHIFT), hide, "spell", end(SHIFT),
                start(DEFAULT), "hint", end(DEFAULT), "footer"), List.of(SHIFT), "name", "spell", "footer");
        expectSlot(List.of("name", "native-slot", start(SHIFT), hide, "unclosed", "footer"), List.of(),
                "name", "unclosed", "footer");
        expectSlot(List.of("name", "native-slot", hide, hide, "footer"), List.of(), "name", "footer");
        expectSlot(List.of("name", "native-slot", "prefix " + hide), List.of(),
                "name", "native-slot", "prefix " + hide);
        KeyOrder order = new KeyOrder();
        order.update(EnumSet.of(CTRL));
        order.update(EnumSet.of(CTRL, SHIFT));
        if (!order.pressed().equals(List.of(CTRL, SHIFT))) throw new AssertionError("Priority changed");
        order.update(EnumSet.of(SHIFT));
        order.update(EnumSet.of(SHIFT, CTRL));
        if (!order.pressed().equals(List.of(SHIFT, CTRL))) throw new AssertionError("Repress priority incorrect");
        order.clear();
        if (!order.pressed().isEmpty()) throw new AssertionError("Failed to clear");
        System.out.println("Tooltip parser and key order: all 24 checks passed.");
    }
}
