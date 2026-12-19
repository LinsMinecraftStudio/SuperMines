package io.github.lijinhong11.supermines.integrates.mre.condition;

import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.mine.Mine;
import io.github.lijinhong11.supermines.api.regen.RegenPoint;
import org.jetbrains.annotations.Nullable;

final class ConditionSupport {
    private ConditionSupport() {}

    static String requiredString(EventCondition condition, String key) {
        Object value = condition.parameters().get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException("Missing condition parameter: " + key);
        }
        return String.valueOf(value).trim();
    }

    static @Nullable String optionalString(EventCondition condition, String key) {
        Object value = condition.parameters().get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    static double doubleParameter(EventCondition condition, String key, double defaultValue) {
        Object value = condition.parameters().get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid condition parameter: " + key, exception);
        }
    }

    static int intParameter(EventCondition condition, String key, int defaultValue) {
        Object value = condition.parameters().get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value == null || String.valueOf(value).isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid condition parameter: " + key, exception);
        }
    }

    static boolean boolParameter(EventCondition condition, String key, boolean defaultValue) {
        Object value = condition.parameters().get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value == null
                ? defaultValue
                : Boolean.parseBoolean(String.valueOf(value).trim());
    }

    static boolean inRange(double value, double minimum, double maximum) {
        return minimum <= maximum && value >= minimum && value <= maximum;
    }

    static @Nullable Mine mine(String mineId) {
        return SuperMines.getInstance().getMineManager().getMine(mineId);
    }

    static @Nullable RegenPoint regenPoint(String pointId) {
        return SuperMines.getInstance().getRegenPointManager().getRegenPoint(pointId);
    }
}
