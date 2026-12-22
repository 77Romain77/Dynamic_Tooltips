package fr.thefortressofthieves.dynamictooltips;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Requests values only for the visible tooltip page; never rewrites ItemStack NBT. */
@Mod.EventBusSubscriber(modid = DynamicTooltips.MOD_ID, value = Dist.CLIENT)
public final class ClientTooltipValues {
    private record Cached(int value, long received) {}
    private record Run(String text, Style style, int start, int end) {}
    private static final Map<String, Cached> CACHE = new HashMap<>();
    private static Connection connection;
    private static long lastRequest;
    private static Set<String> requested = Set.of();

    private static Connection refreshConnection() {
        var listener = Minecraft.getInstance().getConnection();
        Connection live = listener == null ? null : listener.getConnection();
        if (live != connection) {
            reset();
            connection = live;
        }
        return live;
    }
    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { reset(); }
    @SubscribeEvent
    public static void login(ClientPlayerNetworkEvent.LoggingIn event) { reset(); }
    private static void reset() {
        CACHE.clear();
        requested = Set.of();
        lastRequest = 0;
        connection = null;
    }
    static void receive(TooltipValueNetwork.Response message, Connection from) {
        if (refreshConnection() != from) return;
        long now = System.nanoTime();
        for (var entry : message.entries()) {
            if (!requested.contains(entry.key())) continue;
            if (entry.value() == null) CACHE.remove(entry.key());
            else CACHE.put(entry.key(), new Cached(entry.value(), now));
        }
    }

    static List<Component> render(List<Component> lines) {
        Set<String> keys = new LinkedHashSet<>();
        for (Component line : lines) {
            String text = line.getString();
            if (!text.contains(TooltipValueTokens.PREFIX)) continue;
            Matcher matcher = TooltipValueTokens.TOKEN.matcher(text);
            while (matcher.find() && keys.size() < TooltipValueTokens.MAX_KEYS) keys.add(matcher.group(1));
        }
        if (keys.isEmpty()) return lines;
        Connection live = refreshConnection();
        long now = System.nanoTime();
        boolean available = live != null && TooltipValueNetwork.CHANNEL.isRemotePresent(live);
        if (available && (lastRequest == 0 || now - lastRequest >= 500_000_000L)) {
            requested = Set.copyOf(keys);
            lastRequest = now;
            CACHE.entrySet().removeIf(e -> now - e.getValue().received() > 3_000_000_000L);
            TooltipValueNetwork.CHANNEL.sendToServer(new TooltipValueNetwork.Request(List.copyOf(keys)));
        }
        List<Component> result = new ArrayList<>(lines.size());
        for (Component line : lines) {
            String text = line.getString();
            if (!text.contains(TooltipValueTokens.PREFIX)) {
                result.add(line);
                continue;
            }
            Matcher matcher = TooltipValueTokens.TOKEN.matcher(text);
            if (!matcher.find()) { result.add(line); continue; }
            // Preserve all style runs, even if a marker crosses two JSON text components.
            List<Run> runs = new ArrayList<>();
            int[] position = {0};
            line.visit((style, part) -> {
                int start = position[0];
                position[0] += part.length();
                runs.add(new Run(part, style, start, position[0]));
                return Optional.empty();
            }, Style.EMPTY);
            MutableComponent replacement = Component.empty();
            int cursor = 0;
            do {
                appendRange(replacement, runs, cursor, matcher.start());
                Cached value = available ? CACHE.get(matcher.group(1)) : null;
                String visible = value != null && now - value.received() <= 3_000_000_000L
                        ? Integer.toString(value.value()) : "?";
                Style style = runs.stream().filter(r -> r.start() <= matcher.start() && matcher.start() < r.end())
                        .map(Run::style).findFirst().orElse(Style.EMPTY);
                replacement.append(Component.literal(visible).setStyle(style));
                cursor = matcher.end();
            } while (matcher.find());
            appendRange(replacement, runs, cursor, text.length());
            result.add(replacement);
        }
        return result;
    }
    private static void appendRange(MutableComponent out, List<Run> runs, int start, int end) {
        for (Run r : runs) {
            int lo = Math.max(start, r.start()), hi = Math.min(end, r.end());
            if (lo < hi) out.append(Component.literal(r.text().substring(lo-r.start(), hi-r.start()))
                    .setStyle(r.style()));
        }
    }
    private ClientTooltipValues() {}
}
