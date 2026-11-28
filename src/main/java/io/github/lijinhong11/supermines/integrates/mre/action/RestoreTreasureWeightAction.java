package io.github.lijinhong11.supermines.integrates.mre.action;

import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Treasure;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents action that restores weights changed by {@link SetTreasureWeightAction}.
 *
 * <p>Add it to the event's end actions:
 *
 * <pre>{@code
 * end-actions:
 *   - type: supermines_restore_treasure_weight
 * }</pre>
 *
 * <p>It takes no parameters; every treasure whose original weight was recorded in the current
 * event context is restored.
 */
public final class RestoreTreasureWeightAction implements ActionType {
    public static final String ID = "supermines_restore_treasure_weight";

    @Override
    public @NotNull String id() {
        return ID;
    }

    @Override
    public @NotNull ActionResult execute(@NotNull EventAction action, @NotNull EventContext context) {
        for (Map.Entry<String, Object> entry : context.parameters().asMap().entrySet()) {
            if (!entry.getKey().startsWith(SetTreasureWeightAction.ORIGINAL_WEIGHT_PREFIX)) {
                continue;
            }

            String treasureId = entry.getKey().substring(SetTreasureWeightAction.ORIGINAL_WEIGHT_PREFIX.length());
            Treasure treasure = SuperMines.getInstance().getTreasureManager().getTreasure(treasureId);
            if (treasure != null && entry.getValue() instanceof Number original) {
                treasure.setWeight(original.doubleValue());
            }

            context.parameters().remove(entry.getKey());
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
        return Material.REDSTONE;
    }

    @Override
    public @NotNull Collection<String> parameterNames() {
        return List.of();
    }
}
