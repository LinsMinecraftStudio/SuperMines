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
 * A MittelRandomEvents condition that requires a regen point to be waiting for its respawn, or not
 * waiting when {@code pending} is false.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_regen_point_pending
 * parameters:
 *   point: a          # required, regen point id
 *   pending: true     # optional
 * }</pre>
 */
public final class RegenPointPendingCondition implements ConditionType {
    public static final String ID = "supermines_regen_point_pending";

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

        boolean pending = ConditionSupport.boolParameter(condition, "pending", true);
        return SuperMines.getInstance().getRegenPointManager().isPending(point) == pending;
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
        return Material.ENDER_PEARL;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("point", "pending");
    }

    @Override
    public @NotNull EventCondition template() {
        return new EventCondition(this, Map.of("point", "a", "pending", true));
    }
}
