package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.data.PlayerData;
import io.github.lijinhong11.supermines.api.mine.Treasure;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that grants a SuperMines treasure to every selected player.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_give_treasure
 * parameters:
 *   treasure: example_treasure
 *   dropItem: false # optional, drop the item instead of putting it in the inventory
 * }</pre>
 *
 * <p>The treasure is granted directly, so mine block matching and drop weights do not apply. The
 * grant is counted in the player's treasure statistics.
 */
public final class GiveTreasureAction implements ActionType {
    public static final String ID = "supermines_give_treasure";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        Object value = action.parameters().get("treasure");
        if (value == null || String.valueOf(value).isBlank()) {
            return ActionResult.valueNotPresented("treasure");
        }

        String treasureId = String.valueOf(value).trim();
        Treasure treasure = SuperMines.getInstance().getTreasureManager().getTreasure(treasureId);
        if (treasure == null) {
            return ActionResult.invalidValue("treasure", treasureId);
        }

        Object dropValue = action.parameters().get("dropItem");
        boolean dropItem = dropValue != null
                && Boolean.parseBoolean(String.valueOf(dropValue).trim());

        for (Player player : context.getSelectedPlayers()) {
            treasure.giveToPlayer(player, dropItem, null);

            PlayerData data =
                    SuperMines.getInstance().getPlayerDataManager().getOrCreatePlayerData(player.getUniqueId());
            data.addTreasureGot(treasureId);
            SuperMines.getInstance().getPlayerDataManager().savePlayerData(data);
        }
        return ActionResult.success();
    }

    @Override
    public @NotNull Component displayName(@Nullable CommandSender sender) {
        return SuperMines.getInstance().getLanguageManager().getMsgComponent(sender, "mre.action." + ID + ".name");
    }

    @Override
    public @NotNull Component description(@Nullable CommandSender sender) {
        return SuperMines.getInstance()
                .getLanguageManager()
                .getMsgComponent(sender, "mre.action." + ID + ".description");
    }

    @Override
    public @NotNull Material icon() {
        return Material.CHEST;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("treasure", "dropItem");
    }
}
