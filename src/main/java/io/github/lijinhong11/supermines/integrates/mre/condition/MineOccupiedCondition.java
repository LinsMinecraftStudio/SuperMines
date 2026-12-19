package io.github.lijinhong11.supermines.integrates.mre.condition;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents condition that requires a mine to have a number of online players inside it
 * within a range.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_mine_occupied
 * parameters:
 *   mine: mine1        # required, mine id
 *   min: 1             # optional
 *   max: 100           # optional
 * }</pre>
 */
public final class MineOccupiedCondition implements ConditionType {
    public static final String ID = "supermines_mine_occupied";

    @Override
    public @NotNull String type() {
        return ID;
    }

    @Override
    public boolean test(@NotNull EventCondition condition, @NotNull EventContext context) {
        Mine mine = ConditionSupport.mine(ConditionSupport.requiredString(condition, "mine"));
        if (mine == null) {
            return false;
        }

        int players = 0;
        for (Player player : mine.getWorld().getPlayers()) {
            if (mine.isPlayerInMine(player)) {
                players++;
            }
        }

        int minimum = ConditionSupport.intParameter(condition, "min", 1);
        int maximum = ConditionSupport.intParameter(condition, "max", Integer.MAX_VALUE);
        return ConditionSupport.inRange(players, minimum, maximum);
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
        return Material.PLAYER_HEAD;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine", "min", "max");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("mine", "mine1", "min", 1, "max", 100));
    }
}
