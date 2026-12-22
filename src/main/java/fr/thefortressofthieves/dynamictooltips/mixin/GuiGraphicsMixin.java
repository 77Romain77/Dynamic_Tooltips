package fr.thefortressofthieves.dynamictooltips.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.thefortressofthieves.dynamictooltips.ClientTooltipHandler;
import fr.thefortressofthieves.dynamictooltips.TooltipLayout;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {
    // Forge-specific field, not part of the obfuscated vanilla mappings.
    @Shadow(remap = false) private ItemStack tooltipStack;
    @Shadow public abstract PoseStack pose();

    @Unique private float tfot$scale = 1f;
    @Unique private int tfot$anchorX;
    @Unique private int tfot$anchorY;

    @Redirect(method = "renderTooltipInternal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
    private Vector2ic tfot$positionTooltip(ClientTooltipPositioner positioner,
            int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height) {
        tfot$scale = 1f;
        if (tooltipStack.isEmpty() || screenWidth <= 0 || screenHeight <= 0) {
            return positioner.positionTooltip(screenWidth, screenHeight, mouseX, mouseY, width, height);
        }

        float scale = TooltipLayout.scaleFor(screenWidth, screenHeight, width, height);
        Vector2ic position;
        if (scale == 1f) {
            position = positioner.positionTooltip(screenWidth, screenHeight, mouseX, mouseY, width, height);
            if (TooltipLayout.fitsAt(screenWidth, width, position.x())
                    && TooltipLayout.fitsAt(screenHeight, height, position.y())) return position;
            if (ClientTooltipHandler.isAutoScaleDisabled(tooltipStack)) return position;
        } else {
            if (ClientTooltipHandler.isAutoScaleDisabled(tooltipStack)) {
                return positioner.positionTooltip(screenWidth, screenHeight, mouseX, mouseY, width, height);
            }
            position = positioner.positionTooltip(screenWidth, screenHeight, mouseX, mouseY,
                    TooltipLayout.scaledSize(width, scale), TooltipLayout.scaledSize(height, scale));
        }

        tfot$anchorX = TooltipLayout.clamp(screenWidth, width, position.x(), scale);
        tfot$anchorY = TooltipLayout.clamp(screenHeight, height, position.y(), scale);
        tfot$scale = scale;
        return new Vector2i(tfot$anchorX, tfot$anchorY);
    }

    // Use vanilla's own push/pop pair: both the background and every component
    // are scaled around the physical anchor; nothing leaks to subsequent GUI rendering.
    @Inject(method = "renderTooltipInternal", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void tfot$applyScale(CallbackInfo ci) {
        float scale = tfot$scale;
        tfot$scale = 1f;
        if (scale == 1f) return;
        PoseStack pose = pose();
        pose.translate(tfot$anchorX, tfot$anchorY, 0);
        pose.scale(scale, scale, 1f);
        pose.translate(-tfot$anchorX, -tfot$anchorY, 0);
    }
}
