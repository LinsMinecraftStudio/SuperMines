package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that selects SuperMines mines for the following actions.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_select_mines
 * parameters:
 *   mine: first_mine,second_mine # optional, comma separated ids; omit to use the selected worlds
 *   minMinedPercent: 0           # optional, keep mines mined at least this much
 *   maxMinedPercent: 100         # optional, keep mines mined at most this much
 *   amount: 1                    # optional, randomly keep at most this many mines
 * }</pre>
 *
 * <p>The selected mines are stored under {@link #CONTEXT_KEY} for later actions, and their worlds
 * replace the selected worlds so world based actions follow the selection.
 */
public final class SelectMinesAction implements ActionType {
    public static final String ID = "supermines_select_mines";

    /** Context parameter holding the ids of the mines selected by this action. */
    public static final String CONTEXT_KEY = "supermines_selected_mines";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        double minimum = doubleParameter(action.parameters().get("minMinedPercent"), 0.0D);
        double maximum = doubleParameter(action.parameters().get("maxMinedPercent"), 100.0D);
        if (minimum < 0.0D || maximum > 100.0D || minimum > maximum) {
            return ActionResult.doubleRange("minMinedPercent", 0.0D, 100.0D);
        }

        List<Mine> mines = new ArrayList<>();
        Object value = action.parameters().get("mine");
        String filter = value == null ? "" : String.valueOf(value).trim();
        if (filter.isEmpty()) {
            mines.addAll(candidates(context));
        } else {
            for (String part : filter.split(",")) {
                String mineId = part.trim();
                if (mineId.isEmpty()) {
                    continue;
                }

                Mine mine = SuperMines.getInstance().getMineManager().getMine(mineId);
                if (mine == null) {
                    return ActionResult.invalidValue("mine", mineId);
                }
                mines.add(mine);
            }
        }

        mines.removeIf(mine -> {
            double percent = minedPercent(mine);
            return percent < minimum || percent > maximum;
        });

        if (mines.isEmpty()) {
            context.parameters().remove(CONTEXT_KEY);
            return ActionResult.success();
        }

        Collections.shuffle(mines, context.getRandom());
        int amount = action.parameters().getOrDefault("amount", mines.size());
        if (amount > 0 && amount < mines.size()) {
            mines = new ArrayList<>(mines.subList(0, amount));
        }

        Set<World> worlds = new LinkedHashSet<>();
        List<String> ids = new ArrayList<>(mines.size());
        for (Mine mine : mines) {
            worlds.add(mine.getWorld());
            ids.add(mine.getId());
        }

        context.setSelectedWorlds(worlds);
        context.parameters().set(CONTEXT_KEY, List.copyOf(ids));
        return ActionResult.success();
    }

    private List<Mine> candidates(EventContext context) {
        Set<World> worlds = new LinkedHashSet<>(context.getSelectedWorlds());
        List<Mine> mines = new ArrayList<>();
        for (Mine mine : SuperMines.getInstance().getMineManager().getAllMines()) {
            if (worlds.isEmpty() || worlds.contains(mine.getWorld())) {
                mines.add(mine);
            }
        }
        return mines;
    }

    private double minedPercent(Mine mine) {
        int total = mine.getArea().volume();
        if (total <= 0) {
            return 0.0D;
        }
        return ((double) mine.getBlocksBroken() / total) * 100.0D;
    }

    private static double doubleParameter(Object value, double defaultValue) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static int intParameter(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException ignored) {
            return defaultValue;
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
        return Material.IRON_PICKAXE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("mine", "amount", "minMinedPercent", "maxMinedPercent");
    }
}
