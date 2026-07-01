package de.cbnetwork.cbcore.modules.tab;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Manages the player TAB list for all online players.
 * <p>
 * Handles header/footer via Paper's Adventure API with world-specific designs.
 * Supports MiniMessage (text-shadow) for advanced text effects.
 * Resolves LuckPerms prefix/suffix/group through reflection.
 * Sorts players in the tab list by group weight.
 */
public class TABManager {

    private static final String PLACEHOLDERAPI_NAME = "PlaceholderAPI";
    private static final String LUCKPERMS_NAME = "LuckPerms";
    private static final String PLAYER_LIST_KEY = "tab_list_name";
    private static final String BELOW_NAME_OBJECTIVE = "cb_belowname";

    private static final java.util.regex.Pattern NUMBER_PATTERN = java.util.regex.Pattern.compile("-?\\d+");

    private final CBCore plugin;
    private final PlayerDataManager playerDataManager;
    private final TABConfig config;
    private final ConcurrentMap<String, String> groupCache;
    private BukkitTask refreshTask;
    private boolean placeholderApiAvailable;
    private ClassLoader luckPermsClassLoader;

    private Object luckPermsInstance;
    private Method luckPermsGetUserManager;
    private Method userManagerGetUser;
    private Method userGetCachedData;
    private Method cachedDataGetMetaData;
    private Method metaDataGetPrefix;
    private Method metaDataGetSuffix;
    private Method userGetPrimaryGroup;
    private Method luckPermsGetGroupManager;
    private Method groupManagerGetGroup;
    private Method groupGetWeight;

    public TABManager(CBCore plugin, PlayerDataManager playerDataManager, TABConfig config) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.config = config;
        this.groupCache = new ConcurrentHashMap<>();
    }

    /**
     * Initialises the manager. Must be called after construction.
     */
    public void initialize() {
        try {
            this.placeholderApiAvailable = Bukkit.getPluginManager().isPluginEnabled(PLACEHOLDERAPI_NAME);
            resolveLuckPermsReflection();
            registerLuckPermsGroupListener();

            setupBelowNameObjective();

            for (Player player : Bukkit.getOnlinePlayers()) {
                applyToPlayer(player);
            }

            startRefreshTask();
        } catch (Exception e) {
            plugin.getSLF4JLogger().error("Failed to initialise TAB manager", e);
        }
    }

    /**
     * Shuts down the manager.
     */
    public void shutdown() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
        cleanupAllNametagTeams();
        groupCache.clear();
    }

    /**
     * Applies header/footer and tab list name to a player.
     */
    public void applyToPlayer(Player player) {
        try {
            applyHeaderFooter(player);
            updatePlayerListName(player);
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Failed to apply TAB for {}", player.getName(), e);
        }
    }

    /**
     * Sends the correct header/footer design to a player based on conditions.
     */
    public void applyHeaderFooter(Player player) {
        if (!config.isHeaderFooterEnabled()) return;

        TABConfig.DesignConfig design = selectDesign(player);
        if (design == null) return;

        Component header = buildText(design.getHeader(), player, config.isTextShadow());
        Component footer = buildText(design.getFooter(), player, config.isTextShadow());

        player.sendPlayerListHeaderAndFooter(header, footer);
    }

    /**
     * Updates the player list name and nametag team with format and prefix.
     */
    public void updatePlayerListName(Player player) {
        if (!config.isTabListEnabled()) return;

        String playerName = player.getName();

        String formatted = resolveListName(player);

        Component nameComponent = config.isTabListTextShadow()
                ? ColorUtils.toComponentMiniMessage(formatted)
                : ColorUtils.toComponent(formatted);

        player.playerListName(nameComponent);
        int listOrder = getPlayerListOrder(player);
        setPlayerListOrderDirect(player, listOrder);
        resendTabListEntry(player, nameComponent, listOrder);
        playerDataManager.set(player, PLAYER_LIST_KEY, formatted);

        updateNametag(player);
    }

    private void setPlayerListOrderDirect(Player player, int listOrder) {
        try {
            player.setPlayerListOrder(listOrder);
        } catch (Throwable ignored) {
        }
    }

    /**
     * Forces all online clients to refresh a player's tab list entry (name + sort order).
     */
    private void resendTabListEntry(Player player, Component nameComponent, int listOrder) {
        if (!config.isTabListEnabled()) {
            return;
        }

        try {
            player.playerListName(nameComponent);
            player.setPlayerListOrder(listOrder);

            Object craftPlayer = player.getClass().getMethod("getHandle").invoke(player);

            Class<?> packetClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket");
            Class<?> actionClass = Class.forName("net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket$Action");
            Object updateDisplayName = Enum.valueOf((Class<Enum>) actionClass, "UPDATE_DISPLAY_NAME");
            Object updateListOrder = Enum.valueOf((Class<Enum>) actionClass, "UPDATE_LIST_ORDER");

            Constructor<?> packetCtor;
            Object displayNamePacket;
            Object listOrderPacket;
            try {
                // Pre-1.21.4: (Action, Collection)
                packetCtor = packetClass.getDeclaredConstructor(actionClass, Collection.class);
                displayNamePacket = packetCtor.newInstance(updateDisplayName, List.of(craftPlayer));
                listOrderPacket = packetCtor.newInstance(updateListOrder, List.of(craftPlayer));
            } catch (NoSuchMethodException e) {
                // 1.21.4+: (Action, ServerPlayer)
                packetCtor = packetClass.getDeclaredConstructor(actionClass, craftPlayer.getClass());
                displayNamePacket = packetCtor.newInstance(updateDisplayName, craftPlayer);
                listOrderPacket = packetCtor.newInstance(updateListOrder, craftPlayer);
            }

            for (Player viewer : Bukkit.getOnlinePlayers()) {
                if (!viewer.canSee(player)) {
                    continue;
                }
                Object viewerHandle = viewer.getClass().getMethod("getHandle").invoke(viewer);
                Object connection = viewerHandle.getClass().getField("connection").get(viewerHandle);
                Method send = connection.getClass().getMethod("send", Class.forName("net.minecraft.network.protocol.Packet"));
                send.invoke(connection, displayNamePacket);
                send.invoke(connection, listOrderPacket);
            }
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("resendTabListEntry failed for {}", player.getName(), e);
        }
    }

    /**
     * Re-applies tab list order for every online player so clients resort immediately.
     */
    private void refreshAllTabListOrders() {
        if (!config.isTabListEnabled()) {
            return;
        }

        for (Player online : Bukkit.getOnlinePlayers()) {
            try {
                String formatted = resolveListName(online);
                Component nameComponent = config.isTabListTextShadow()
                        ? ColorUtils.toComponentMiniMessage(formatted)
                        : ColorUtils.toComponent(formatted);
                int listOrder = getPlayerListOrder(online);
                setPlayerListOrderDirect(online, listOrder);
                resendTabListEntry(online, nameComponent, listOrder);
            } catch (Exception e) {
                plugin.getSLF4JLogger().warn("refreshAllTabListOrders failed for {}", online.getName(), e);
            }
        }
    }

    /**
     * Updates the nametag above the player's head using scoreboard teams.
     * Creates the team on EVERY online player's scoreboard (per-player)
     * because Paper 1.21.3 ignores main-scoreboard teams for nametags.
     */
    private void updateNametag(Player player) {
        String teamName = "cb_nt_" + player.getEntityId();

        String format = config.getFormat();
        int nameIndex = format.indexOf("%player_name%");
        String prefixFormat = nameIndex >= 0 ? format.substring(0, nameIndex) : "";
        String suffixFormat = nameIndex >= 0 ? format.substring(nameIndex + "%player_name%".length()) : "";

        String lpPrefixResolved = resolvePrefix(player);
        String lpSuffixResolved = resolveSuffix(player);

        String prefix = prefixFormat
                .replace("%luckperms_prefix%", lpPrefixResolved != null ? lpPrefixResolved : "")
                .replace("%luckperms_suffix%", lpSuffixResolved != null ? lpSuffixResolved : "")
                .replace("%prefix%", lpPrefixResolved != null ? lpPrefixResolved : "")
                .replace("%suffix%", lpSuffixResolved != null ? lpSuffixResolved : "");

        if (placeholderApiAvailable) {
            prefix = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, prefix);
        }

        if (prefix == null || prefix.isEmpty()) {
            prefix = "&7";
        }

        NamedTextColor nameColor = lastColorFromLegacy(prefix);
        Component prefixComponent = ColorUtils.toComponent(prefix);

        Component suffixComponent = null;
        if (!suffixFormat.isEmpty()) {
            String suffix = suffixFormat
                    .replace("%luckperms_prefix%", lpPrefixResolved != null ? lpPrefixResolved : "")
                    .replace("%luckperms_suffix%", lpSuffixResolved != null ? lpSuffixResolved : "")
                    .replace("%prefix%", lpPrefixResolved != null ? lpPrefixResolved : "")
                    .replace("%suffix%", lpSuffixResolved != null ? lpSuffixResolved : "");

            if (placeholderApiAvailable) {
                suffix = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, suffix);
            }

            if (!suffix.isEmpty()) {
                suffixComponent = ColorUtils.toComponent(suffix);
            }
        }

        // Apply to main scoreboard (legacy fallback)
        Scoreboard mainBoard = Bukkit.getScoreboardManager().getMainScoreboard();
        Team mainTeam = mainBoard.getTeam(teamName);
        if (mainTeam == null) {
            mainTeam = mainBoard.registerNewTeam(teamName);
        }
        mainTeam.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        if (nameColor != null) mainTeam.color(nameColor);
        mainTeam.prefix(prefixComponent);
        if (suffixComponent != null) {
            mainTeam.suffix(suffixComponent);
        }
        if (!mainTeam.hasEntry(player.getName())) {
            mainTeam.addEntry(player.getName());
        }

        // Apply to every online player's scoreboard (Paper 1.21.3 workaround)
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Scoreboard vsb = viewer.getScoreboard();
            Team vt = vsb.getTeam(teamName);
            if (vt == null) {
                vt = vsb.registerNewTeam(teamName);
            }
            vt.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            if (nameColor != null) vt.color(nameColor);
            vt.prefix(prefixComponent);
            if (suffixComponent != null) {
                vt.suffix(suffixComponent);
            }
            if (!vt.hasEntry(player.getName())) {
                vt.addEntry(player.getName());
            }
        }

        String actualPrefix = LegacyComponentSerializer.legacySection().serialize(prefixComponent);
        plugin.getSLF4JLogger().debug("Nametag '{}' prefix='{}' color='{}' for '{}'",
                teamName, actualPrefix, nameColor, player.getName());
    }

    /**
     * Extracts the last Minecraft color code from a legacy string and returns it as NamedTextColor.
     * Returns null if no color code is found.
     */
    private NamedTextColor lastColorFromLegacy(String legacy) {
        if (legacy == null || legacy.isEmpty()) return null;
        NamedTextColor last = null;
        for (int i = 0; i < legacy.length() - 1; i++) {
            char c = legacy.charAt(i);
            if (c != '&' && c != '§') continue;
            last = switch (legacy.charAt(i + 1)) {
                case '0' -> NamedTextColor.BLACK;
                case '1' -> NamedTextColor.DARK_BLUE;
                case '2' -> NamedTextColor.DARK_GREEN;
                case '3' -> NamedTextColor.DARK_AQUA;
                case '4' -> NamedTextColor.DARK_RED;
                case '5' -> NamedTextColor.DARK_PURPLE;
                case '6' -> NamedTextColor.GOLD;
                case '7' -> NamedTextColor.GRAY;
                case '8' -> NamedTextColor.DARK_GRAY;
                case '9' -> NamedTextColor.BLUE;
                case 'a' -> NamedTextColor.GREEN;
                case 'b' -> NamedTextColor.AQUA;
                case 'c' -> NamedTextColor.RED;
                case 'd' -> NamedTextColor.LIGHT_PURPLE;
                case 'e' -> NamedTextColor.YELLOW;
                case 'f' -> NamedTextColor.WHITE;
                case 'r' -> null;
                default -> last;
            };
        }
        return last;
    }

    /**
     * Removes the nametag team for a player.
     */
    public void removeNametagTeam(Player player) {
        String teamName = "cb_nt_" + player.getEntityId();
        // Clean from main scoreboard
        Scoreboard mainBoard = Bukkit.getScoreboardManager().getMainScoreboard();
        Team mainTeam = mainBoard.getTeam(teamName);
        if (mainTeam != null) {
            mainTeam.unregister();
        }
        // Clean from all online players' scoreboards
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Team vt = viewer.getScoreboard().getTeam(teamName);
            if (vt != null) {
                vt.unregister();
            }
        }
    }

    /**
     * Cleans up all nametag teams on shutdown.
     */
    private void cleanupAllNametagTeams() {
        Scoreboard mainBoard = Bukkit.getScoreboardManager().getMainScoreboard();
        mainBoard.getTeams().stream()
                .filter(t -> t.getName().startsWith("cb_nt_"))
                .forEach(Team::unregister);
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            viewer.getScoreboard().getTeams().stream()
                    .filter(t -> t.getName().startsWith("cb_nt_"))
                    .forEach(Team::unregister);
        }
    }

    /**
     * Selects the matching design for a player based on display conditions.
     */
    private TABConfig.DesignConfig selectDesign(Player player) {
        for (Map.Entry<String, TABConfig.DesignConfig> entry : config.getDesigns().entrySet()) {
            String name = entry.getKey();
            TABConfig.DesignConfig design = entry.getValue();

            if ("default".equals(name)) continue;

            String condition = design.getDisplayCondition();
            if (condition != null && !condition.isEmpty() && evaluateCondition(player, condition)) {
                return design;
            }
        }
        return config.getDesigns().get("default");
    }

    /**
     * Evaluates a condition like {@code %world%=test}.
     */
    private boolean evaluateCondition(Player player, String condition) {
        int eqIndex = condition.indexOf('=');
        if (eqIndex == -1) return false;

        String placeholder = condition.substring(0, eqIndex).trim();
        String expectedValue = condition.substring(eqIndex + 1).trim();

        String resolved;
        if (placeholderApiAvailable) {
            resolved = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, placeholder);
        } else {
            resolved = placeholder;
        }

        if (placeholder.equalsIgnoreCase("%world%")) {
            return player.getWorld().getName().equalsIgnoreCase(expectedValue);
        }
        return resolved != null && resolved.equals(expectedValue);
    }

    /**
     * Returns the tab list order for a player.
     * Higher values are shown higher in the tab list (closer to the top).
     */
    private int getPlayerListOrder(Player player) {
        String mode = config.getSortingMode();
        if ("luckperms".equalsIgnoreCase(mode)) {
            return getLuckPermsGroupWeight(player);
        }
        return getConfigGroupListOrder(player);
    }

    /**
     * Maps the configured group list to tab list order.
     * The first group in {@code groups-weight} gets the highest order (top),
     * the last group gets the lowest order (bottom).
     */
    private int getConfigGroupListOrder(Player player) {
        String group = getPlayerGroup(player);
        List<String> groups = config.getGroupsWeight();
        if (groups.isEmpty()) {
            return 0;
        }

        for (int i = 0; i < groups.size(); i++) {
            if (groups.get(i).equalsIgnoreCase(group)) {
                return groups.size() - 1 - i;
            }
        }
        return 0;
    }

    /**
     * Returns the LuckPerms weight of the player's primary group.
     */
    private int getLuckPermsGroupWeight(Player player) {
        if (luckPermsInstance == null || groupManagerGetGroup == null || groupGetWeight == null) {
            return getConfigGroupListOrder(player);
        }

        try {
            String groupName = getPlayerGroup(player);
            Object groupManager = luckPermsGetGroupManager.invoke(luckPermsInstance);
            Object group = groupManagerGetGroup.invoke(groupManager, groupName);
            if (group == null) {
                return 0;
            }

            Object weight = groupGetWeight.invoke(group);
            if (weight instanceof OptionalInt optionalWeight) {
                return optionalWeight.orElse(0);
            }
        } catch (Exception ignored) {
        }
        return 0;
    }



    /**
     * Resolves the LuckPerms prefix for a player via reflection.
     */
    private String resolvePrefix(Player player) {
        if (luckPermsInstance == null) return "";
        try {
            Object userManager = luckPermsGetUserManager.invoke(luckPermsInstance);
            Object user = userManagerGetUser.invoke(userManager, player.getUniqueId());
            if (user == null) return "";
            Object data = userGetCachedData.invoke(user);
            Object meta = cachedDataGetMetaData.invoke(data);
            String prefix = (String) metaDataGetPrefix.invoke(meta);
            return prefix != null ? prefix : "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Resolves the LuckPerms suffix for a player via reflection.
     */
    private String resolveSuffix(Player player) {
        if (luckPermsInstance == null) return "";
        try {
            Object userManager = luckPermsGetUserManager.invoke(luckPermsInstance);
            Object user = userManagerGetUser.invoke(userManager, player.getUniqueId());
            if (user == null) return "";
            Object data = userGetCachedData.invoke(user);
            Object meta = cachedDataGetMetaData.invoke(data);
            String suffix = (String) metaDataGetSuffix.invoke(meta);
            return suffix != null ? suffix : "";
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Gets the primary LuckPerms group for a player.
     */
    private String getPlayerGroup(Player player) {
        if (luckPermsInstance == null) {
            return "default";
        }

        try {
            Object userManager = luckPermsGetUserManager.invoke(luckPermsInstance);
            Object user = userManagerGetUser.invoke(userManager, player.getUniqueId());
            if (user == null) {
                return "default";
            }
            return (String) userGetPrimaryGroup.invoke(user);
        } catch (Exception e) {
            return "default";
        }
    }

    /**
     * Invalidates the cached group for a player.
     */
    public void invalidateGroupCache(Player player) {
        groupCache.remove(player.getUniqueId().toString());
    }

    /**
     * Refreshes TAB formatting and list order after a group change.
     */
    public void refreshPlayerGroup(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        invalidateGroupCache(player);
        applyToPlayer(player);
        refreshAllTabListOrders();
    }

    /**
     * Builds a Component from text lines with placeholder resolution.
     */
    private Component buildText(List<String> lines, Player player, boolean miniMessage) {
        List<String> parsed = lines;
        if (placeholderApiAvailable) {
            parsed = lines.stream()
                    .map(line -> me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, line))
                    .toList();
        }
        return miniMessage
                ? ColorUtils.toComponentMiniMessage(parsed)
                : ColorUtils.toComponent(parsed);
    }

    /**
     * Starts the periodic refresh task.
     */
    private void startRefreshTask() {
        refreshTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, () -> {
            Map<UUID, String[]> headers = new HashMap<>();
            Map<UUID, String[]> footers = new HashMap<>();
            Map<UUID, String> listNames = new HashMap<>();
            Map<UUID, Integer> belowScores = new HashMap<>();

            TABConfig.BelowNameConfig bn = config.getBelowName();

            for (Player player : Bukkit.getOnlinePlayers()) {
                try {
                    UUID uuid = player.getUniqueId();

                    // Resolve header/footer
                    if (config.isHeaderFooterEnabled()) {
                        TABConfig.DesignConfig design = selectDesign(player);
                        if (design != null) {
                            List<String> h = resolvePlaceholders(player, design.getHeader());
                            List<String> f = resolvePlaceholders(player, design.getFooter());
                            headers.put(uuid, h.toArray(new String[0]));
                            footers.put(uuid, f.toArray(new String[0]));
                        }
                    }

                    // Resolve tab list name
                    if (config.isTabListEnabled()) {
                        String formatted = resolveListName(player);
                        listNames.put(uuid, formatted);
                    }

                    // Resolve below name score
                    if (bn.isEnabled()) {
                        String resolved = resolvePlaceholdersSingle(player, bn.getFancyValue());
                        int score = extractNumber(resolved, bn.getFancyValueDefault());
                        belowScores.put(uuid, score);
                    }
                } catch (Exception e) {
                    plugin.getSLF4JLogger().warn("TAB async refresh failed for {}", player.getName(), e);
                }
            }

            // Apply on main thread
            Bukkit.getScheduler().runTask(plugin, () -> {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    try {
                        UUID uuid = player.getUniqueId();

                        if (config.isHeaderFooterEnabled() && headers.containsKey(uuid)) {
                            Component header = buildText(headers.get(uuid), config.isTextShadow());
                            Component footer = buildText(footers.get(uuid), config.isTextShadow());
                            player.sendPlayerListHeaderAndFooter(header, footer);
                        }

                        if (config.isTabListEnabled() && listNames.containsKey(uuid)) {
                            String formatted = listNames.get(uuid);
                            Component nameComponent = config.isTabListTextShadow()
                                    ? ColorUtils.toComponentMiniMessage(formatted)
                                    : ColorUtils.toComponent(formatted);
                            int listOrder = getPlayerListOrder(player);
                            player.playerListName(nameComponent);
                            setPlayerListOrderDirect(player, listOrder);
                            resendTabListEntry(player, nameComponent, listOrder);
                            playerDataManager.set(player, PLAYER_LIST_KEY, formatted);

                            updateNametag(player);
                        }
                    } catch (Exception e) {
                        plugin.getSLF4JLogger().warn("TAB sync refresh failed for {}", player.getName(), e);
                    }
                }

                updateBelowName(belowScores);
            });
        }, 0L, config.getHeaderFooterUpdateInterval());
    }

    private String resolveListName(Player player) {
        String format = config.getFormat();
        String playerName = player.getName();

        String formatted = format.replace("%player_name%", playerName);

        String lpPrefix = resolvePrefix(player);
        String lpSuffix = resolveSuffix(player);
        formatted = formatted
                .replace("%luckperms_prefix%", lpPrefix != null ? lpPrefix : "")
                .replace("%luckperms_suffix%", lpSuffix != null ? lpSuffix : "")
                .replace("%prefix%", lpPrefix != null ? lpPrefix : "")
                .replace("%suffix%", lpSuffix != null ? lpSuffix : "");

        if (placeholderApiAvailable) {
            formatted = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, formatted);
        }

        return formatted;
    }

    private List<String> resolvePlaceholders(Player player, List<String> lines) {
        if (!placeholderApiAvailable) return lines;
        return lines.stream()
                .map(line -> me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, line))
                .toList();
    }

    private String resolvePlaceholdersSingle(Player player, String text) {
        if (!placeholderApiAvailable) return text;
        return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
    }

    private Component buildText(String[] lines, boolean miniMessage) {
        List<String> list = lines.length == 0 ? List.of() : Arrays.asList(lines);
        return miniMessage
                ? ColorUtils.toComponentMiniMessage(list)
                : ColorUtils.toComponent(list);
    }

    private void updateBelowName(Map<UUID, Integer> scores) {
        TABConfig.BelowNameConfig bn = config.getBelowName();
        if (!bn.isEnabled()) return;

        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Objective obj = board.getObjective(BELOW_NAME_OBJECTIVE);
        if (obj == null) return;

        for (Map.Entry<UUID, Integer> entry : scores.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) {
                obj.getScore(player.getName()).setScore(entry.getValue());
            }
        }

        obj.displayName(ColorUtils.toComponentMiniMessage(bn.getTitle()));
    }

    private void setupBelowNameObjective() {
        TABConfig.BelowNameConfig bn = config.getBelowName();
        if (!bn.isEnabled()) return;

        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        Objective existing = board.getObjective(BELOW_NAME_OBJECTIVE);
        if (existing != null) {
            existing.unregister();
        }

        Objective obj = board.registerNewObjective(BELOW_NAME_OBJECTIVE, "dummy",
                ColorUtils.toComponentMiniMessage(bn.getTitle()));
        obj.setDisplaySlot(DisplaySlot.BELOW_NAME);
    }

    private int extractNumber(String text, String fallback) {
        var matcher = NUMBER_PATTERN.matcher(text);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group());
            } catch (NumberFormatException ignored) {}
        }
        var fallbackMatcher = NUMBER_PATTERN.matcher(fallback);
        if (fallbackMatcher.find()) {
            try {
                return Integer.parseInt(fallbackMatcher.group());
            } catch (NumberFormatException ignored) {}
        }
        return 0;
    }

    /**
     * Resolves LuckPerms API methods via reflection.
     */
    private void resolveLuckPermsReflection() {
        if (!Bukkit.getPluginManager().isPluginEnabled(LUCKPERMS_NAME)) {
            plugin.getSLF4JLogger().info("LuckPerms not found – TAB without prefix/suffix");
            return;
        }
        try {
            Class<?> luckPermsClass = Class.forName("net.luckperms.api.LuckPerms");
            Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
            Method getMethod = providerClass.getMethod("get");
            this.luckPermsInstance = getMethod.invoke(null);
            this.luckPermsClassLoader = luckPermsInstance.getClass().getClassLoader();

            this.luckPermsGetUserManager = luckPermsClass.getMethod("getUserManager");

            Class<?> userManagerClass = luckPermsGetUserManager.getReturnType();
            this.userManagerGetUser = userManagerClass.getMethod("getUser", UUID.class);

            Class<?> userClass = Class.forName("net.luckperms.api.model.user.User");
            this.userGetCachedData = userClass.getMethod("getCachedData");
            this.userGetPrimaryGroup = userClass.getMethod("getPrimaryGroup");

            this.luckPermsGetGroupManager = luckPermsClass.getMethod("getGroupManager");
            Class<?> groupManagerClass = luckPermsGetGroupManager.getReturnType();
            this.groupManagerGetGroup = groupManagerClass.getMethod("getGroup", String.class);

            Class<?> groupClass = Class.forName("net.luckperms.api.model.group.Group");
            this.groupGetWeight = groupClass.getMethod("getWeight");

            Class<?> cachedDataClass = Class.forName("net.luckperms.api.cacheddata.CachedDataManager");
            this.cachedDataGetMetaData = cachedDataClass.getMethod("getMetaData");

            Class<?> metaDataClass = Class.forName("net.luckperms.api.cacheddata.CachedMetaData");
            this.metaDataGetPrefix = metaDataClass.getMethod("getPrefix");
            this.metaDataGetSuffix = metaDataClass.getMethod("getSuffix");

            plugin.getSLF4JLogger().info("LuckPerms hook established");
        } catch (Exception e) {
            this.luckPermsInstance = null;
            this.luckPermsClassLoader = null;
            this.luckPermsGetGroupManager = null;
            this.groupManagerGetGroup = null;
            this.groupGetWeight = null;
            plugin.getSLF4JLogger().info("LuckPerms API not available – TAB without prefix/suffix");
        }
    }

    /**
     * Listens for LuckPerms group updates and refreshes TAB immediately.
     */
    private void registerLuckPermsGroupListener() {
        if (luckPermsInstance == null) {
            return;
        }

        registerLuckPermsEvent("net.luckperms.api.event.user.UserDataRecalculateEvent");
        registerLuckPermsEvent("net.luckperms.api.event.user.UserDataRefreshEvent");
        registerLuckPermsEvent("net.luckperms.api.event.node.NodeAddEvent");
        registerLuckPermsEvent("net.luckperms.api.event.node.NodeRemoveEvent");
        plugin.getSLF4JLogger().info("LuckPerms group update listeners registered");
    }

    private void registerLuckPermsEvent(String eventClassName) {
        if (luckPermsInstance == null || luckPermsClassLoader == null) {
            return;
        }

        try {
            Class<?> eventBusClass = Class.forName("net.luckperms.api.event.EventBus", true, luckPermsClassLoader);
            Class<?> eventClass = Class.forName(eventClassName, true, luckPermsClassLoader);
            Class<?> listenerClass = Class.forName("net.luckperms.api.event.EventBus$EventListener", true, luckPermsClassLoader);

            Object eventBus = luckPermsInstance.getClass().getMethod("getEventBus").invoke(luckPermsInstance);
            Object listener = java.lang.reflect.Proxy.newProxyInstance(
                    listenerClass.getClassLoader(),
                    new Class<?>[] { listenerClass },
                    (proxy, method, args) -> {
                        if ("execute".equals(method.getName()) && args != null && args.length == 1) {
                            handleLuckPermsUserDataRecalculate(args[0]);
                        }
                        return null;
                    }
            );

            Method subscribe = eventBusClass.getMethod("subscribe", Object.class, Class.class, listenerClass);
            subscribe.invoke(eventBus, plugin, eventClass, listener);
        } catch (ClassNotFoundException ignored) {
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("Failed to register LuckPerms listener for {}", eventClassName, e);
        }
    }

    private void handleLuckPermsUserDataRecalculate(Object event) {
        try {
            UUID uuid = resolveLuckPermsEventUserUuid(event);
            if (uuid == null) {
                return;
            }

            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                Player player = Bukkit.getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    refreshPlayerGroup(player);
                }
            }, 2L);
        } catch (Exception e) {
            plugin.getSLF4JLogger().warn("LuckPerms group update handling failed", e);
        }
    }

    private UUID resolveLuckPermsEventUserUuid(Object event) throws Exception {
        Method getUser = null;
        for (Method method : event.getClass().getMethods()) {
            if ("getUser".equals(method.getName()) && method.getParameterCount() == 0) {
                getUser = method;
                break;
            }
        }

        if (getUser != null) {
            Object user = getUser.invoke(event);
            if (user != null) {
                return (UUID) user.getClass().getMethod("getUniqueId").invoke(user);
            }
        }

        Method getTarget = null;
        for (Method method : event.getClass().getMethods()) {
            if ("getTarget".equals(method.getName()) && method.getParameterCount() == 0) {
                getTarget = method;
                break;
            }
        }

        if (getTarget != null) {
            Object target = getTarget.invoke(event);
            if (target != null && target.getClass().getName().endsWith(".User")) {
                return (UUID) target.getClass().getMethod("getUniqueId").invoke(target);
            }
        }

        return null;
    }
}
