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
    private static void testLayout() {
        if (TooltipLayout.scaleFor(320, 240, 100, 120) != 1f)
            throw new AssertionError("Fitting tooltip shrank");
        if (TooltipLayout.scaleFor(320, 240, 312, 232) != 1f)
            throw new AssertionError("Exact fit shrank");
        if (TooltipLayout.clamp(320, 100, 50, 1f) != 50)
            throw new AssertionError("Native fitting placement changed");
        if (TooltipLayout.clamp(320, 100, -10, 1f) != 9)
            throw new AssertionError("Offscreen left not corrected");
        if (TooltipLayout.clamp(320, 100, 300, 1f) != 211)
            throw new AssertionError("Offscreen right not corrected");
        if (TooltipLayout.clamp(320, 312, 999, 1f) != 4)
            throw new AssertionError("Exact fit not clamped");
        java.util.Random random = new java.util.Random(42);
        for (int i = 0; i < 10000; i++) {
            int sw = 80 + random.nextInt(1600), sh = 60 + random.nextInt(900);
            int w = 1 + random.nextInt(4000), h = 1 + random.nextInt(4000);
            float scale = TooltipLayout.scaleFor(sw, sh, w, h);
            boolean oversized = w + 8 > sw || h + 8 > sh;
            if (!(scale > 0 && scale <= 1) || oversized != (scale < 1))
                throw new AssertionError("Invalid scale");
            int x = TooltipLayout.clamp(sw, w, random.nextInt(sw * 4) - sw, scale);
            int y = TooltipLayout.clamp(sh, h, random.nextInt(sh * 4) - sh, scale);
            int margin = oversized ? 5 : 0;
            if (x - 4.0 * scale < margin - 0.0001 || y - 4.0 * scale < margin - 0.0001
                    || x + (w + 4.0) * scale > sw - margin + 0.0001
                    || y + (h + 4.0) * scale > sh - margin + 0.0001)
                throw new AssertionError("Tooltip outside viewport: " + sw + "x" + sh
                        + " tooltip " + w + "x" + h + " scale " + scale + " pos " + x + "," + y);
        }
    }

    private static void testValueTokens() {
        var matcher = TooltipValueTokens.TOKEN.matcher("Réserve : [[TFOT:VALUE:tfot_test_souls]]/100");
        if (!matcher.find() || !matcher.group(1).equals("tfot_test_souls") || matcher.find())
            throw new AssertionError("Invalid inline value marker");
        if (TooltipValueTokens.TOKEN.matcher("[[TFOT:SHIFT:START]]").find()
                || TooltipValueTokens.TOKEN.matcher("[[TFOT:VALUE:global.secret]]").find()
                || TooltipValueTokens.validKey("caster.secret")
                || TooltipValueTokens.validKey("x".repeat(65)))
            throw new AssertionError("Unexpected token or unsafe key accepted");
        var source = List.of("[[TFOT:DEFAULT:START]]", "History", "[[TFOT:DEFAULT:END]]",
                "[[TFOT:SHIFT:START]]", "Reserve [[TFOT:VALUE:tfot_test_souls]]/100",
                "[[TFOT:SHIFT:END]]", "MYTHIQUE");
        expect(source, List.of(), "History", "MYTHIQUE");
        expect(source, List.of(TooltipSections.Mode.SHIFT),
                "Reserve [[TFOT:VALUE:tfot_test_souls]]/100", "MYTHIQUE");
    }

    public static void main(String[] args) {
        testValueTokens();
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
        String noScale = TooltipSections.DISABLE_AUTO_SCALE;
        expect(List.of("name", noScale, "ordinary"), List.of(), "name", "ordinary");
        expect(List.of("name", start(SHIFT), noScale, "spell", end(SHIFT), "footer"),
                List.of(), "name", "footer");
        expect(List.of("name", start(SHIFT), noScale, "spell", end(SHIFT), "footer"),
                List.of(SHIFT), "name", "spell", "footer");
        expectSlot(List.of("name", "native-slot", noScale, hide, "attributes"),
                List.of(), "name", "attributes");
        expect(List.of("name", start(SHIFT), noScale, "unclosed"),
                List.of(), "name", "unclosed");
        expect(List.of("name", "prefix " + noScale), List.of(), "name", "prefix " + noScale);
        testLayout();
        KeyOrder order = new KeyOrder();
        order.update(EnumSet.of(CTRL));
        order.update(EnumSet.of(CTRL, SHIFT));
        if (!order.pressed().equals(List.of(CTRL, SHIFT))) throw new AssertionError("Priority changed");
        order.update(EnumSet.of(SHIFT));
        order.update(EnumSet.of(SHIFT, CTRL));
        if (!order.pressed().equals(List.of(SHIFT, CTRL))) throw new AssertionError("Repress priority incorrect");
        order.clear();
        if (!order.pressed().isEmpty()) throw new AssertionError("Failed to clear");
        System.out.println("Tooltip parser, key order and layout checks passed.");
    }
}
