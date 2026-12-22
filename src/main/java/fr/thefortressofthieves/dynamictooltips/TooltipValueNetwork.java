package fr.thefortressofthieves.dynamictooltips;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Optional, bounded, read-only client/server channel. */
@Mod.EventBusSubscriber(modid = DynamicTooltips.MOD_ID)
public final class TooltipValueNetwork {
    private static final String PROTOCOL = "1";
    static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DynamicTooltips.MOD_ID, "values"), () -> PROTOCOL,
            NetworkRegistry.acceptMissingOr(PROTOCOL), NetworkRegistry.acceptMissingOr(PROTOCOL));
    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    static void register() {
        CHANNEL.registerMessage(0, Request.class, Request::encode, Request::decode,
                TooltipValueNetwork::request, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Response.class, Response::encode, Response::decode,
                TooltipValueNetwork::response, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    record Request(List<String> keys) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(keys.size());
            keys.forEach(k -> b.writeUtf(k, TooltipValueTokens.MAX_KEY_LENGTH));
        }
        static Request decode(FriendlyByteBuf b) {
            int n = checkedCount(b);
            List<String> keys = new ArrayList<>(n);
            for (int i = 0; i < n; i++) keys.add(b.readUtf(TooltipValueTokens.MAX_KEY_LENGTH));
            return new Request(List.copyOf(keys));
        }
    }
    record Entry(String key, Integer value) {}
    record Response(List<Entry> entries) {
        void encode(FriendlyByteBuf b) {
            b.writeVarInt(entries.size());
            for (Entry entry : entries) {
                b.writeUtf(entry.key(), TooltipValueTokens.MAX_KEY_LENGTH);
                b.writeBoolean(entry.value() != null);
                if (entry.value() != null) b.writeInt(entry.value());
            }
        }
        static Response decode(FriendlyByteBuf b) {
            int n = checkedCount(b);
            List<Entry> entries = new ArrayList<>(n);
            for (int i = 0; i < n; i++)
                entries.add(new Entry(b.readUtf(TooltipValueTokens.MAX_KEY_LENGTH),
                        b.readBoolean() ? b.readInt() : null));
            return new Response(List.copyOf(entries));
        }
    }
    private static int checkedCount(FriendlyByteBuf b) {
        int n = b.readVarInt();
        if (n < 0 || n > TooltipValueTokens.MAX_KEYS)
            throw new IllegalArgumentException("Invalid tooltip value count");
        return n;
    }
    private static void request(Request req, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null || !CHANNEL.isRemotePresent(sender.connection.connection)) return;
            long now = System.nanoTime();
            UUID id = sender.getUUID();
            Long last = LAST_REQUEST.get(id);
            if (last != null && now - last < 250_000_000L) return;
            LAST_REQUEST.put(id, now);
            List<Entry> entries = new ArrayList<>();
            for (String key : req.keys().stream().distinct().toList()) {
                // Never accept another player's identity or arbitrary variable scopes from the client.
                if (TooltipValueConfig.allowed(key))
                    entries.add(new Entry(key, MythicTooltipValues.read(sender, key)));
            }
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> sender), new Response(List.copyOf(entries)));
        });
        ctx.setPacketHandled(true);
    }
    private static void response(Response message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientTooltipValues.receive(message, ctx.getNetworkManager())));
        ctx.setPacketHandled(true);
    }
    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_REQUEST.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public static void stopped(ServerStoppingEvent event) {
        LAST_REQUEST.clear();
        MythicTooltipValues.reset();
    }
    private TooltipValueNetwork() {}
}
