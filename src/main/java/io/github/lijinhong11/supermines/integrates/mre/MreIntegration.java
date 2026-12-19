package io.github.lijinhong11.supermines.integrates.mre;

import io.github.lijinhong11.mittelrandomevents.api.MittelRandomEventsAPI;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.integrates.mre.action.*;
import io.github.lijinhong11.supermines.integrates.mre.condition.*;
import java.util.List;
import org.bukkit.Bukkit;

/**
 * Registers SuperMines action and condition types in MittelRandomEvents.
 */
public final class MreIntegration {
    private MreIntegration() {}

    public static void register() {
        MittelRandomEventsAPI.registerActionType(new SelectMinesAction());
        MittelRandomEventsAPI.registerActionType(new MineResetAction());
        MittelRandomEventsAPI.registerActionType(new RegenPointRespawnAction());
        MittelRandomEventsAPI.registerActionType(new GiveTreasureAction());
        MittelRandomEventsAPI.registerActionType(new SetTreasureWeightAction());
        MittelRandomEventsAPI.registerActionType(new RestoreTreasureWeightAction());
        MittelRandomEventsAPI.registerActionType(new TeleportToMineAction());

        MittelRandomEventsAPI.registerCondition(new MineMinedPercentCondition());
        MittelRandomEventsAPI.registerCondition(new MineBlocksBrokenCondition());
        MittelRandomEventsAPI.registerCondition(new MineResetCountdownCondition());
        MittelRandomEventsAPI.registerCondition(new MineOccupiedCondition());
        MittelRandomEventsAPI.registerCondition(new PlayerInMineCondition());
        MittelRandomEventsAPI.registerCondition(new RegenPointPendingCondition());
        MittelRandomEventsAPI.registerCondition(new RegenPointCountdownCondition());

        SuperMines.getInstance().getLogger().info("Registered MittelRandomEvents expansion.");
    }

    public static void unregister() {
        if (!Bukkit.getPluginManager().isPluginEnabled("MittelRandomEvents")) {
            return;
        }

        try {
            for (String id : actionIds()) {
                MittelRandomEventsAPI.unregisterActionType(id);
            }
            for (String id : conditionIds()) {
                MittelRandomEventsAPI.unregisterCondition(id);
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

    private static List<String> conditionIds() {
        return List.of(
                MineMinedPercentCondition.ID,
                MineBlocksBrokenCondition.ID,
                MineResetCountdownCondition.ID,
                MineOccupiedCondition.ID,
                PlayerInMineCondition.ID,
                RegenPointPendingCondition.ID,
                RegenPointCountdownCondition.ID);
    }
}
