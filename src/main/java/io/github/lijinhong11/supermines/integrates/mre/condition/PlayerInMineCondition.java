package io.github.lijinhong11.supermines.integrates.mre.condition;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import io.github.lijinhong11.supermines.integrates.mre.action.SelectMinesAction;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents condition that requires at least one selected player to be inside a mine.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_player_in_mine
 * parameters:
 *   mine: mine1 # optional; omit to use the mines selected by Select Mines or the selected worlds
 * }</pre>
 */
public final class PlayerInMineCondition implements ConditionType {
    public static final String ID = "supermines_player_in_mine";

    @Override
    public @NotNull String type() {
        return ID;
    }

    @Override
    public boolean test(@NotNull EventCondition condition, @NotNull EventContext context) {
        Collection<Player> players = context.getSelectedPlayers();
        if (players.isEmpty()) {
            return false;
        }

        List<Mine> mines = candidateMines(condition, context);
        for (Player player : players) {
            for (Mine mine : mines) {
                if (mine.isPlayerInMine(player)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<Mine> candidateMines(EventCondition condition, EventContext context) {
        List<Mine> mines = new ArrayList<>();
        String mineId = ConditionSupport.optionalString(condition, "mine");
        if (mineId != null) {
            Mine mine = ConditionSupport.mine(mineId);
            if (mine != null) {
                mines.add(mine);
            }
            return mines;
        }

        Object selected = context.parameters().get(SelectMinesAction.CONTEXT_KEY);
        if (selected instanceof Collection<?> ids && !ids.isEmpty()) {
            for (Object id : ids) {
                if (id == null) {
                    continue;
                }
                Mine mine = ConditionSupport.mine(String.valueOf(id));
                if (mine != null) {
                    mines.add(mine);
                }
            }
            return mines;
        }

        Set<World> worlds = Set.copyOf(context.getSelectedWorlds());
        for (Mine mine : SuperMines.getInstance().getMineManager().getAllMines()) {
            if (worlds.contains(mine.getWorld())) {
                mines.add(mine);
            }
        }
        return mines;
    }

    @Override
    public @NotNull Component displayName(@Nullable CommandSender sender) {
        return SuperMines.getInstance().getLanguageManager().getMsgComponent(sender, "mre.condition." + ID + ".name");
    }

    @Override
    public @NotNull Component description(@Nullable CommandSender sender) {
        return SuperMines.getInstance()
                .getLanguageManager()
                .getMsgComponent(sender, "mre.condition." + ID + ".description");
    }

    @Override
    public @NotNull Material icon() {
        return Material.COMPASS;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("mine", "mine1"));
    }
}
