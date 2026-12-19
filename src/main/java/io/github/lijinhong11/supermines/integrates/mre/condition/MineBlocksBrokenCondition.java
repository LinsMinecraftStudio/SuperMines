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
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents condition that requires a mine to have broken a number of blocks within a
 * range during the current reset cycle.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_mine_blocks_broken
 * parameters:
 *   mine: mine1      # required, mine id
 *   min: 0           # optional
 *   max: 1000        # optional
 * }</pre>
 */
public final class MineBlocksBrokenCondition implements ConditionType {
    public static final String ID = "supermines_mine_blocks_broken";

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

        int minimum = ConditionSupport.intParameter(condition, "min", 0);
        int maximum = ConditionSupport.intParameter(condition, "max", Integer.MAX_VALUE);
        return ConditionSupport.inRange(mine.getBlocksBroken(), minimum, maximum);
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
        return Material.IRON_PICKAXE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine", "min", "max");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("mine", "mine1", "min", 0, "max", 1000));
    }
}
