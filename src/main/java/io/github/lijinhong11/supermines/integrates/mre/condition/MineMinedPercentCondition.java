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
 * A MittelRandomEvents condition that requires a mine to be mined within a percentage range.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_mine_mined_percent
 * parameters:
 *   mine: mine1          # required, mine id
 *   minMinedPercent: 0   # optional
 *   maxMinedPercent: 100 # optional
 * }</pre>
 */
public final class MineMinedPercentCondition implements ConditionType {
    public static final String ID = "supermines_mine_mined_percent";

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

        double minimum = ConditionSupport.doubleParameter(condition, "minMinedPercent", 0.0D);
        double maximum = ConditionSupport.doubleParameter(condition, "maxMinedPercent", 100.0D);
        int total = mine.getArea().volume();
        double percent = total <= 0 ? 0.0D : ((double) mine.getBlocksBroken() / total) * 100.0D;
        return ConditionSupport.inRange(percent, minimum, maximum);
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
        return Material.DIAMOND_PICKAXE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine", "minMinedPercent", "maxMinedPercent");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("mine", "mine1", "minMinedPercent", 0.0D, "maxMinedPercent", 100.0D));
    }
}
