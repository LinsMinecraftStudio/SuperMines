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
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that resets SuperMines mines.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_reset_mines
 * parameters:
 *   mine: example_mine # optional, omit to reset every mine in the selected worlds
 * }</pre>
 *
 * <p>Without a {@code mine} parameter the action resets the mines selected by {@code
 * supermines_select_mines}, or every mine located in the worlds selected by the current event
 * context, so it combines with the built-in {@code select_worlds} action.
 */
public final class MineResetAction implements ActionType {
    public static final String ID = "supermines_reset_mines";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        Object value = action.parameters().get("mine");
        String mineId = value == null ? "" : String.valueOf(value).trim();

        if (!mineId.isEmpty()) {
            Mine mine = SuperMines.getInstance().getMineManager().getMine(mineId);
            if (mine == null) {
                return ActionResult.invalidValue("mine", mineId);
            }

            reset(mine);
            return ActionResult.success();
        }

        List<String> selected = context.parameters().get(SelectMinesAction.CONTEXT_KEY);
        if (selected != null && !selected.isEmpty()) {
            for (String id : selected) {
                Mine mine = SuperMines.getInstance().getMineManager().getMine(id);
                if (mine != null) {
                    reset(mine);
                }
            }
            return ActionResult.success();
        }

        for (Mine mine : minesInSelectedWorlds(context)) {
            reset(mine);
        }
        return ActionResult.success();
    }

    private List<Mine> minesInSelectedWorlds(EventContext context) {
        Set<World> worlds = new HashSet<>(context.getSelectedWorlds());
        List<Mine> mines = new ArrayList<>();
        for (Mine mine : SuperMines.getInstance().getMineManager().getAllMines()) {
            if (worlds.contains(mine.getWorld())) {
                mines.add(mine);
            }
        }
        return mines;
    }

    private void reset(Mine mine) {
        SuperMines.getInstance().getTaskMaker().runMineResetTaskNow(mine);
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
        return Material.DIAMOND_PICKAXE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine");
    }
}
