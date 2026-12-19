package io.github.lijinhong11.supermines.integrates.mre.condition;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.regen.RegenPoint;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents condition that requires a pending regen point to respawn within a range of
 * seconds. Regen points that are ready never pass.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_regen_point_countdown
 * parameters:
 *   point: a          # required, regen point id
 *   minSeconds: 0     # optional
 *   maxSeconds: 300   # optional
 * }</pre>
 */
public final class RegenPointCountdownCondition implements ConditionType {
    public static final String ID = "supermines_regen_point_countdown";

    @Override
    public @NotNull String type() {
        return ID;
    }

    @Override
    public boolean test(@NotNull EventCondition condition, @NotNull EventContext context) {
        RegenPoint point = ConditionSupport.regenPoint(ConditionSupport.requiredString(condition, "point"));
        if (point == null) {
            return false;
        }

        long untilRespawn = SuperMines.getInstance().getRegenPointManager().getUntilResetTime(point);
        if (untilRespawn < 0) {
            return false;
        }

        double minimum = ConditionSupport.doubleParameter(condition, "minSeconds", 0.0D) * 1000.0D;
        double maximum = ConditionSupport.doubleParameter(condition, "maxSeconds", 3600.0D) * 1000.0D;
        return ConditionSupport.inRange(untilRespawn, minimum, maximum);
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
        return List.of("point", "minSeconds", "maxSeconds");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("point", "a", "minSeconds", 0, "maxSeconds", 300));
    }
}
