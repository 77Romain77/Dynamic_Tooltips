package fr.thefortressofthieves.dynamictooltips;

import com.mojang.blaze3d.platform.InputConstants;
import fr.thefortressofthieves.dynamictooltips.TooltipSections.Mode;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = DynamicTooltips.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientTooltipHandler {
    private static final KeyOrder KEYS = new KeyOrder();
    private static Screen trackedScreen;

    private static void updateKeys() {
        Minecraft client = Minecraft.getInstance();
        if (client.screen != trackedScreen) {
            KEYS.clear();
            trackedScreen = client.screen;
        }
        if (client.screen == null || !client.isWindowActive()) {
            KEYS.clear();
            return;
        }
        long window = client.getWindow().getWindow();
        EnumSet<Mode> down = EnumSet.noneOf(Mode.class);
        if (down(window, GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT)) down.add(Mode.SHIFT);
        if (down(window, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)) down.add(Mode.CTRL);
        if (down(window, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT)) down.add(Mode.ALT);
        if (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_TAB)) down.add(Mode.TAB);
        KEYS.update(down);
    }

    private static boolean down(long window, int left, int right) {
        return InputConstants.isKeyDown(window, left) || InputConstants.isKeyDown(window, right);
    }

    @SubscribeEvent
    public static void onKeyPressed(ScreenEvent.KeyPressed.Pre event) { updateKeys(); }

    @SubscribeEvent
    public static void onKeyReleased(ScreenEvent.KeyReleased.Pre event) { updateKeys(); }

    // Curios adds its slot label at normal priority; filter after it has run.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(ItemTooltipEvent event) {
        // Do not filter the startup search index or other non-GUI tooltip queries.
        if (event.getEntity() == null || Minecraft.getInstance().screen == null) return;
        List<Component> lines = event.getToolTip();
        updateKeys();
        List<Component> filtered = TooltipSections.filter(lines,
                line -> ChatFormatting.stripFormatting(line.getString()), KEYS.pressed(),
                ClientTooltipHandler::isCuriosSlotLine);
        filtered = ClientTooltipValues.render(filtered);
        if (filtered != lines) {
            lines.clear();
            lines.addAll(filtered);
        }
    }

    // Match the native translation key only; do not remove user-authored text or attributes.
    private static boolean isCuriosSlotLine(Component line) {
        return line.getContents() instanceof TranslatableContents contents
                && "curios.tooltip.slot".equals(contents.getKey());
    }

    /**
     * Inspect the original lore, not the filtered page. Called only when the
     * rendered tooltip actually needs to move or shrink.
     */
    public static boolean isAutoScaleDisabled(ItemStack stack) {
        CompoundTag display = stack.getTagElement("display");
        if (display == null) return false;
        ListTag lore = display.getList("Lore", Tag.TAG_STRING);
        for (int i = 0; i < lore.size(); i++) {
            try {
                Component line = Component.Serializer.fromJson(lore.getString(i));
                if (line != null && TooltipSections.DISABLE_AUTO_SCALE.equals(
                        ChatFormatting.stripFormatting(line.getString()))) return true;
            } catch (com.google.gson.JsonParseException ignored) {
                // Invalid lore cannot enable a directive.
            }
        }
        return false;
    }

    private ClientTooltipHandler() {}
}
