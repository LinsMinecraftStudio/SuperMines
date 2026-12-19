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
 * A MittelRandomEvents condition that requires the next automatic reset of a mine to happen within
 * a range of seconds. Mines without an active automatic reset never pass.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_mine_reset_countdown
 * parameters:
 *   mine: mine1       # required, mine id
 *   minSeconds: 0     # optional
 *   maxSeconds: 300   # optional
 * }</pre>
 */
public final class MineResetCountdownCondition implements ConditionType {
    public static final String ID = "supermines_mine_reset_countdown";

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

        long untilReset = SuperMines.getInstance().getTaskMaker().getMineUntilResetTime(mine);
        if (untilReset < 0) {
            return false;
        }

        double minimum = ConditionSupport.doubleParameter(condition, "minSeconds", 0.0D) * 1000.0D;
        double maximum = ConditionSupport.doubleParameter(condition, "maxSeconds", 3600.0D) * 1000.0D;
        return ConditionSupport.inRange(untilReset, minimum, maximum);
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
        return Material.CLOCK;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine", "minSeconds", "maxSeconds");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("mine", "mine1", "minSeconds", 0, "maxSeconds", 300));
    }
}
