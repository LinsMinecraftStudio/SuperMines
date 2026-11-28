package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Treasure;
import java.util.Collection;
import java.util.List;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that temporarily changes a treasure's drop weight.
 *
 * <p>Configuration:
 *
 * <pre>{@code
 * type: supermines_change_treasure_weight
 * parameters:
 *   treasure: example_treasure
 *   weight: 10
 * }</pre>
 *
 * <p>The original weight is stored in the event context. Add
 * {@link RestoreTreasureWeightAction} to the event's end actions to restore it when the event
 * finishes; without that, the new weight lasts until a reload. The change is in memory only and is
 * never written to {@code treasures.yml}.
 */
public final class SetTreasureWeightAction implements ActionType {
    public static final String ID = "supermines_change_treasure_weight";

    /** Context parameter prefix under which original weights are stored for restoration. */
    public static final String ORIGINAL_WEIGHT_PREFIX = "supermines_treasure_weight_original.";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        Object treasureValue = action.parameters().get("treasure");
        if (treasureValue == null || String.valueOf(treasureValue).isBlank()) {
            return ActionResult.valueNotPresented("treasure");
        }

        Object weightValue = action.parameters().get("weight");
        if (weightValue == null || String.valueOf(weightValue).isBlank()) {
            return ActionResult.valueNotPresented("weight");
        }

        double weight;
        try {
            weight = Double.parseDouble(String.valueOf(weightValue).trim());
        } catch (NumberFormatException exception) {
            return ActionResult.invalidValue("weight", String.valueOf(weightValue));
        }
        if (!Double.isFinite(weight) || weight <= 0) {
            return ActionResult.invalidValue("weight", String.valueOf(weightValue));
        }

        String treasureId = String.valueOf(treasureValue).trim();
        Treasure treasure = SuperMines.getInstance().getTreasureManager().getTreasure(treasureId);
        if (treasure == null) {
            return ActionResult.invalidValue("treasure", treasureId);
        }

        String originalKey = ORIGINAL_WEIGHT_PREFIX + treasureId;
        if (!context.parameters().contains(originalKey)) {
            context.parameters().set(originalKey, treasure.getWeight());
        }

        treasure.setWeight(weight);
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
        return Material.EMERALD;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of("treasure", "weight");
    }
}
