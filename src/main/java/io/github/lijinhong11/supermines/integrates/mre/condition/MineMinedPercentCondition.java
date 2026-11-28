package io.github.lijinhong11.supermines.integrates.mre.condition;

import io.github.lijinhong11.mittelrandomevents.api.event.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import java.util.LinkedHashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A MittelRandomEvents condition that requires a mine to be mined within a percentage range.
 *
 * <p>MittelRandomEvents 1.0.3 offers no third-party condition registry: persisted conditions are
 * decoded by a hardcoded loader, so this condition is not registered yet. It is kept ready for a
 * future registration API or for programmatic events.
 */
public final class MineMinedPercentCondition implements EventCondition {
    public static final String TYPE = "supermines_mine_mined_percent";

    private final String mineId;
    private final double minimum;
    private final double maximum;

    public MineMinedPercentCondition(@NotNull String mineId, double minimum, double maximum) {
        if (mineId.isBlank()) {
            throw new IllegalArgumentException("Mine id must not be blank");
        }
        if (!Double.isFinite(minimum)
                || !Double.isFinite(maximum)
                || minimum < 0.0D
                || maximum > 100.0D
                || minimum > maximum) {
            throw new IllegalArgumentException("Invalid mined percentage range: " + minimum + "-" + maximum);
        }

        this.mineId = mineId;
        this.minimum = minimum;
        this.maximum = maximum;
    }

    @Override
    public @NotNull String type() {
        return TYPE;
    }

    @Override
    public Map<String, Object> parameters() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("mine", mineId);
        values.put("minMinedPercent", minimum);
        values.put("maxMinedPercent", maximum);
        return values;
    }

    @Override
    public boolean test(@NotNull EventContext context) {
        Mine mine = SuperMines.getInstance().getMineManager().getMine(mineId);
        if (mine == null) {
            return false;
        }

        int total = mine.getArea().volume();
        double percent = total <= 0 ? 0.0D : ((double) mine.getBlocksBroken() / total) * 100.0D;
        return percent >= minimum && percent <= maximum;
    }

    @Override
    public @NotNull Component displayName(@Nullable CommandSender sender) {
        return SuperMines.getInstance().getLanguageManager().getMsgComponent(sender, "mre.condition." + TYPE + ".name");
    }

    @Override
    public Component description(@Nullable CommandSender sender) {
        return SuperMines.getInstance()
                .getLanguageManager()
                .getMsgComponent(sender, "mre.condition." + TYPE + ".description");
    }

    @Override
    public @NotNull Material icon() {
        return Material.DIAMOND_PICKAXE;
    }
}
