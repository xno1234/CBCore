package de.cbnetwork.cbcore.modules.juwelen;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class JuwelenPlaceholderExpansion extends PlaceholderExpansion {

    private final JuwelenManager manager;

    public JuwelenPlaceholderExpansion(JuwelenManager manager) {
        this.manager = manager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "eco";
    }

    @Override
    public @NotNull String getAuthor() {
        return "CBCore";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "0";

        if (params.equals("juwelen")) {
            double balance = manager.getBalance(player.getUniqueId());
            return String.format("%,.0f", balance);
        }
        return null;
    }
}
