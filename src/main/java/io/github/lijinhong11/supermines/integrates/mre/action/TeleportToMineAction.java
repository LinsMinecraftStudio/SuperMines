package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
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
 *   mine: example_mine # optional, omit to pick a random selected mine
 * }</pre>
 *
 * <p>Without a {@code mine} parameter a mine is picked randomly from {@code
 * supermines_select_mines}, or from the mines in the selected worlds. The mine's teleport location
 * is used when configured; otherwise players are placed on the safe top of the mine area.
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
        String mineId = value == null ? "" : String.valueOf(value).trim();

        Mine mine;
        if (mineId.isEmpty()) {
            mine = pickMine(context);
            if (mine == null) {
                return ActionResult.valueNotPresented("mine");
            }
        } else {
            mine = SuperMines.getInstance().getMineManager().getMine(mineId);
            if (mine == null) {
                return ActionResult.invalidValue("mine", mineId);
            }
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

    private Mine pickMine(EventContext context) {
        List<String> selected = context.parameters().get(SelectMinesAction.CONTEXT_KEY);
        List<Mine> candidates = new ArrayList<>();
        if (selected != null) {
            for (String id : selected) {
                Mine mine = SuperMines.getInstance().getMineManager().getMine(id);
                if (mine != null) {
                    candidates.add(mine);
                }
            }
        }

        if (candidates.isEmpty()) {
            Set<World> worlds = new HashSet<>(context.getSelectedWorlds());
            for (Mine mine : SuperMines.getInstance().getMineManager().getAllMines()) {
                if (worlds.contains(mine.getWorld())) {
                    candidates.add(mine);
                }
            }
        }

        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(context.getRandom().nextInt(candidates.size()));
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
