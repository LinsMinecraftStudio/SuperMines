package io.github.lijinhong11.supermines.integrates.mre;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import java.util.Collection;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that teleports every selected player to a mine.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_teleport_to_mine
 * parameters:
 *   mine: example_mine
 * }</pre>
 *
 * <p>The mine's teleport location is used when configured; otherwise players are placed on the
 * safe top of the mine area.
 */
public final class TeleportToMineAction implements ActionType {
    public static final String ID = "supermines_teleport_to_mine";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        Object value = action.parameters().get("mine");
        if (value == null || String.valueOf(value).isBlank()) {
            return ActionResult.valueNotPresented("mine");
        }

        String mineId = String.valueOf(value).trim();
        Mine mine = SuperMines.getInstance().getMineManager().getMine(mineId);
        if (mine == null) {
            return ActionResult.invalidValue("mine", mineId);
        }

        Location destination = mine.getTeleportLocation();
        if (destination != null) {
            teleport(context, destination);
            return ActionResult.success();
        }

        // The safe top location reads blocks, so resolve it on the mine's region thread.
        SuperMines.getInstance()
                .getTaskMaker()
                .runSync(mine.getCenterLocation(), () -> teleport(context, mine.getSafeTopLocation()));
        return ActionResult.success();
    }

    private void teleport(EventContext context, Location destination) {
        for (Player player : context.getSelectedPlayers()) {
            player.teleportAsync(destination);
        }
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
        return Material.ENDER_PEARL;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine");
    }
}
