package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.regen.RegenPoint;
import io.github.lijinhong11.supermines.managers.RegenPointManager;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that immediately respawns SuperMines regen points.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_respawn_regen_points
 * parameters:
 *   point: example_point # optional, omit to respawn every point in the selected worlds
 * }</pre>
 */
public final class RegenPointRespawnAction implements ActionType {
    public static final String ID = "supermines_respawn_regen_points";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        Object value = action.parameters().get("point");
        String pointId = value == null ? "" : String.valueOf(value).trim();

        RegenPointManager manager = SuperMines.getInstance().getRegenPointManager();
        if (!pointId.isEmpty()) {
            RegenPoint point = manager.getRegenPoint(pointId);
            if (point == null) {
                return ActionResult.invalidValue("point", pointId);
            }

            manager.respawnNow(point);
            return ActionResult.success();
        }

        Set<World> worlds = new HashSet<>(context.getSelectedWorlds());
        for (RegenPoint point : manager.getAllRegenPoints()) {
            if (worlds.contains(point.getWorld())) {
                manager.respawnNow(point);
            }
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
        return Material.DIAMOND_ORE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("point");
    }
}
