package fr.thefortressofthieves.dynamictooltips;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

final class TooltipValueConfig {
    static final ForgeConfigSpec SPEC;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ALLOWED;
    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.push("values");
        ALLOWED = builder.comment("MythicMobs player integer variables allowed in dynamic tooltips.",
                        "Only the viewing player's own variables can be read.")
                .defineListAllowEmpty("allowedMythicVariables", List.of("tfot_test_souls"),
                        x -> x instanceof String s && TooltipValueTokens.validKey(s));
        builder.pop();
        SPEC = builder.build();
    }
    static boolean allowed(String key) {
        return TooltipValueTokens.validKey(key) && ALLOWED.get().contains(key);
    }
    private TooltipValueConfig() {}
}
