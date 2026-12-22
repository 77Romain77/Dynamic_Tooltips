package fr.thefortressofthieves.dynamictooltips;

import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** Optional read-only access to the MythicMobs player registry on hybrid servers. */
final class MythicTooltipValues {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static Access access;
    private static long nextProbe;
    private static boolean warned;

    static Integer read(ServerPlayer player, String key) {
        try {
            if (access != null && !access.enabled()) access = null;
            if (access == null) {
                long now = System.nanoTime();
                if (nextProbe != 0 && now < nextProbe) return null;
                nextProbe = now + 5_000_000_000L;
                access = new Access(player);
            }
            return access.read(player.getUUID(), key);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            access = null;
            nextProbe = System.nanoTime() + 5_000_000_000L;
            if (!warned) {
                warned = true;
                LOGGER.warn("[TFOT Tooltips] MythicMobs player variable bridge unavailable: {}", e.toString());
            }
            return null;
        }
    }

    static void reset() {
        access = null;
        nextProbe = 0;
        warned = false;
    }

    private static final class Access {
        private final Object mythic;
        private final Method bukkitPlayer, adapt, isEnabled, getSkillManager, getCaster,
                getVariables, getInt;
        private final Class<?> variableHolder;

        Access(ServerPlayer player) throws ReflectiveOperationException {
            Class<?> bukkit = findBukkit(player);
            Object manager = bukkit.getMethod("getPluginManager").invoke(null);
            Class<?> pluginManager = Class.forName("org.bukkit.plugin.PluginManager", false, bukkit.getClassLoader());
            mythic = pluginManager.getMethod("getPlugin", String.class).invoke(manager, "MythicMobs");
            if (mythic == null) throw new IllegalStateException("MythicMobs absent");
            ClassLoader loader = mythic.getClass().getClassLoader();
            isEnabled = Class.forName("org.bukkit.plugin.Plugin", false, loader).getMethod("isEnabled");
            if (!enabled()) throw new IllegalStateException("MythicMobs disabled");
            bukkitPlayer = bukkit.getMethod("getPlayer", UUID.class);
            Class<?> entity = Class.forName("org.bukkit.entity.Entity", false, loader);
            Class<?> abstractEntity = Class.forName("io.lumine.mythic.api.adapters.AbstractEntity", false, loader);
            adapt = Class.forName("io.lumine.mythic.bukkit.BukkitAdapter", false, loader)
                    .getMethod("adapt", entity);
            getSkillManager = mythic.getClass().getMethod("getSkillManager");
            getCaster = Class.forName("io.lumine.mythic.core.skills.SkillExecutor", false, loader)
                    .getMethod("getCaster", abstractEntity);
            variableHolder = Class.forName("io.lumine.mythic.core.skills.variables.VariableHolder", false, loader);
            getVariables = variableHolder.getMethod("getVariables");
            getInt = Class.forName("io.lumine.mythic.core.skills.variables.VariableRegistry", false, loader)
                    .getMethod("getInt", String.class);
        }
        boolean enabled() throws ReflectiveOperationException { return (boolean) isEnabled.invoke(mythic); }
        Integer read(UUID id, String key) throws ReflectiveOperationException {
            Object player = bukkitPlayer.invoke(null, id);
            if (player == null) return null;
            Object caster = getCaster.invoke(getSkillManager.invoke(mythic), adapt.invoke(null, player));
            if (!variableHolder.isInstance(caster)) return null;
            Object registry = getVariables.invoke(caster);
            if (registry == null) return null;
            return (Integer) getInt.invoke(registry, key);
        }
        private static Class<?> findBukkit(ServerPlayer player) throws ClassNotFoundException {
            for (ClassLoader loader : new ClassLoader[]{
                    player.getServer().getClass().getClassLoader(),
                    Thread.currentThread().getContextClassLoader(),
                    MythicTooltipValues.class.getClassLoader()}) {
                if (loader == null) continue;
                try { return Class.forName("org.bukkit.Bukkit", false, loader); }
                catch (ClassNotFoundException | LinkageError ignored) {}
            }
            throw new ClassNotFoundException("org.bukkit.Bukkit");
        }
    }
    private MythicTooltipValues() {}
}
