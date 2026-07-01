package de.cbnetwork.cbcore.modules.scoreboard;

import de.cbnetwork.cbcore.CBCore;
import de.cbnetwork.cbcore.managers.PlayerDataManager;
import de.cbnetwork.cbcore.utils.ColorUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages per-player sidebar scoreboards.
 * <p>
 * Creates individual {@link Scoreboard} instances for each player using the
 * Bukkit Scoreboard API with a Team-based approach for line display. Supports
 * PlaceholderAPI placeholders, world-dependent configurations, and automatic
 * refresh via a scheduled task.
 */
public class ScoreboardManager {

    private static final String PLACEHOLDERAPI_NAME = "PlaceholderAPI";
    private static final String OBJECTIVE_NAME = "cb_sidebar";
    private static final String TEAM_PREFIX = "cb_line_";
    private static final int MAX_LINES = 15;

    private static final String[] ENTRIES = {
            "§1", "§2", "§3", "§4", "§5", "§6", "§7", "§8",
            "§9", "§a", "§b", "§c", "§d", "§e", "§f"
    };

    private final CBCore plugin;
    private final PlayerDataManager playerDataManager;
    private final ScoreboardConfig config;
    private final Map<UUID, Scoreboard> playerScoreboards;
    private boolean placeholderApiAvailable;
    private String lastTitle;
    private List<String> lastLines;
    private BukkitTask updateTask;

    /**
     * Creates a new ScoreboardManager.
     *
     * @param plugin            the main plugin instance
     * @param playerDataManager the player data manager
     * @param config            the scoreboard configuration
     */
    public ScoreboardManager(CBCore plugin, PlayerDataManager playerDataManager, ScoreboardConfig config) {
        this.plugin = plugin;
        this.playerDataManager = playerDataManager;
        this.config = config;
        this.playerScoreboards = new ConcurrentHashMap<>();
    }

    /**
     * Initialises the manager: checks for PlaceholderAPI, creates scoreboards
     * for all online players, and starts the update task.
     */
    public void initialize() {
        this.placeholderApiAvailable = Bukkit.getPluginManager().isPluginEnabled(PLACEHOLDERAPI_NAME);
        this.lastTitle = config.getTitle();
        this.lastLines = List.copyOf(config.getLines());

        for (Player player : Bukkit.getOnlinePlayers()) {
            createScoreboard(player);
        }

        startUpdateTask();
    }

    /**
     * Shuts down the manager: cancels the update task and clears all scoreboards.
     */
    public void shutdown() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        playerScoreboards.clear();
    }

    /**
     * Creates a new scoreboard for a player based on their current world.
     *
     * @param player the target player
     */
    public void createScoreboard(Player player) {
        ScoreboardConfig.WorldConfig worldConfig = getEffectiveConfig(player);
        Scoreboard scoreboard = buildScoreboard(worldConfig);
        player.setScoreboard(scoreboard);
        playerScoreboards.put(player.getUniqueId(), scoreboard);
    }

    /**
     * Removes a player's cached scoreboard entry.
     *
     * @param player the player to remove
     */
    public void removeScoreboard(Player player) {
        playerScoreboards.remove(player.getUniqueId());
    }

    /**
     * Recreates the scoreboard for a player when they change worlds.
     *
     * @param player the player who changed worlds
     */
    public void onWorldChange(Player player) {
        createScoreboard(player);
    }

    /**
     * Gets the effective configuration for a player based on their current world.
     *
     * @param player the player
     * @return the world-specific or default configuration
     */
    private ScoreboardConfig.WorldConfig getEffectiveConfig(Player player) {
        return config.getWorldConfig(player.getWorld().getName());
    }

    /**
     * Builds a Scoreboard with an objective and team-based lines.
     *
     * @param worldConfig the configuration to use
     * @return the built Scoreboard
     */
    private Scoreboard buildScoreboard(ScoreboardConfig.WorldConfig worldConfig) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective(OBJECTIVE_NAME, "dummy",
                ColorUtils.toComponentMiniMessage(worldConfig.getTitle()));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);

        List<String> lines = worldConfig.getLines();
        for (int i = 0; i < lines.size() && i < MAX_LINES; i++) {
            String entry = ENTRIES[i];
            Team team = scoreboard.registerNewTeam(TEAM_PREFIX + i);
            team.addEntry(entry);
            team.prefix(ColorUtils.toComponentMiniMessage(lines.get(i)));
            objective.getScore(entry).setScore(lines.size() - i);
        }

        return scoreboard;
    }

    /**
     * Updates all scoreboard lines with current placeholder values.
     */
    public void updateScoreboards() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                updatePlayerScoreboard(player);
            } catch (Exception e) {
                plugin.getSLF4JLogger().warn("Failed to update scoreboard for {}", player.getName(), e);
            }
        }
    }

    /**
     * Updates a single player's scoreboard lines with resolved placeholders.
     *
     * @param player the player to update
     */
    private void updatePlayerScoreboard(Player player) {
        ScoreboardConfig.WorldConfig worldConfig = getEffectiveConfig(player);
        Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());

        if (scoreboard == null || needsRebuild(scoreboard, worldConfig)) {
            createScoreboard(player);
            return;
        }

        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            createScoreboard(player);
            return;
        }

        objective.displayName(ColorUtils.toComponentMiniMessage(
                resolvePlaceholders(player, worldConfig.getTitle())
        ));

        List<String> lines = worldConfig.getLines();
        for (int i = 0; i < lines.size() && i < MAX_LINES; i++) {
            Team team = scoreboard.getTeam(TEAM_PREFIX + i);
            if (team != null) {
                String resolved = resolvePlaceholders(player, lines.get(i));
                team.prefix(ColorUtils.toComponentMiniMessage(resolved));
            }
        }
    }

    /**
     * Resolves PlaceholderAPI placeholders in a string for a given player.
     *
     * @param player the player
     * @param text   the text with placeholders
     * @return the text with placeholders replaced
     */
    private String resolvePlaceholders(Player player, String text) {
        if (text.contains("%date%")) {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(config.getDateFormat());
            text = text.replace("%date%", LocalDateTime.now().format(formatter));
        }
        if (placeholderApiAvailable) {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
        }
        return text;
    }

    /**
     * Checks whether a player's scoreboard needs to be rebuilt based on
     * configuration changes (title or lines differ).
     *
     * @param scoreboard  the current scoreboard
     * @param worldConfig the target configuration
     * @return true if a rebuild is needed
     */
    private boolean needsRebuild(Scoreboard scoreboard, ScoreboardConfig.WorldConfig worldConfig) {
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            return true;
        }
        return !worldConfig.getTitle().equals(lastTitle)
                || !worldConfig.getLines().equals(lastLines);
    }

    /**
     * Starts the periodic scoreboard update task.
     */
    private void startUpdateTask() {
        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateScoreboards,
                0L, config.getUpdateInterval());
    }
}
