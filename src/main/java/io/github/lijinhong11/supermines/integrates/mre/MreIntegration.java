package io.github.lijinhong11.supermines.integrates.mre;

import io.github.lijinhong11.mittelrandomevents.api.MittelRandomEventsAPI;
import io.github.lijinhong11.supermines.SuperMines;
import java.util.List;

import io.github.lijinhong11.supermines.integrates.mre.action.*;
import org.bukkit.Bukkit;

/**
 * Registers SuperMines action types in MittelRandomEvents.
 *
 * <p>Only call these methods after checking {@link #isAvailable()}, so this class is never
 * initialized while MittelRandomEvents is missing.
 */
public final class MreIntegration {
    private MreIntegration() {}

    public static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("MittelRandomEvents");
    }

    public static void register() {
        if (!isAvailable()) {
            return;
        }

        MittelRandomEventsAPI.registerActionType(new SelectMinesAction());
        MittelRandomEventsAPI.registerActionType(new MineResetAction());
        MittelRandomEventsAPI.registerActionType(new RegenPointRespawnAction());
        MittelRandomEventsAPI.registerActionType(new GiveTreasureAction());
        MittelRandomEventsAPI.registerActionType(new SetTreasureWeightAction());
        MittelRandomEventsAPI.registerActionType(new RestoreTreasureWeightAction());
        MittelRandomEventsAPI.registerActionType(new TeleportToMineAction());

        SuperMines.getInstance().getLogger().info("Registered MittelRandomEvents expansion.");
    }

    public static void unregister() {
        if (!isAvailable()) {
            return;
        }

        try {
            for (String id : actionIds()) {
                MittelRandomEventsAPI.unregisterActionType(id);
            }
        } catch (IllegalStateException ignored) {
            // MittelRandomEvents is already shutting down.
        }
    }

    private static List<String> actionIds() {
        return List.of(
                SelectMinesAction.ID,
                MineResetAction.ID,
                RegenPointRespawnAction.ID,
                GiveTreasureAction.ID,
                SetTreasureWeightAction.ID,
                RestoreTreasureWeightAction.ID,
                TeleportToMineAction.ID);
    }
}
