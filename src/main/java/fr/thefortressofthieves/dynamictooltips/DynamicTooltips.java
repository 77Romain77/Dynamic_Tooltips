package fr.thefortressofthieves.dynamictooltips;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

@Mod(DynamicTooltips.MOD_ID)
public final class DynamicTooltips {
    public static final String MOD_ID = "tfot_dynamic_tooltips";

    public DynamicTooltips() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, TooltipValueConfig.SPEC);
        TooltipValueNetwork.register();
    }
}
