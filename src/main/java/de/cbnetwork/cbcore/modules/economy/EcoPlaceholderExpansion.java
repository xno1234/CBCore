package de.cbnetwork.cbcore.modules.economy;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class EcoPlaceholderExpansion extends PlaceholderExpansion {

    private final EconomyManager manager;

    public EcoPlaceholderExpansion(EconomyManager manager) {
        this.manager = manager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "vault";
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

        double balance = manager.getBalance(player.getUniqueId());

        return switch (params) {
            case "eco_balance" -> String.format("%,.0f", balance);
            case "eco_balance_fixed" -> String.format("%,.0f", balance);
            case "eco_balance_commas" -> String.format("%,.0f", balance);
            case "eco_balance_formatted" -> String.format("%,.0f", balance);
            default -> null;
        };
    }
}
