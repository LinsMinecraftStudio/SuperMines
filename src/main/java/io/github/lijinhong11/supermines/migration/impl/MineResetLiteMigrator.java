package io.github.lijinhong11.supermines.migration.impl;

import io.github.lijinhong11.supermines.api.mine.MessageBroadcastMode;
import io.github.lijinhong11.supermines.migration.AbstractMineMigrator;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Converts MineResetLite mine settings into the shared migration data model.
 */
public final class MineResetLiteMigrator extends AbstractMineMigrator {
    private static final String PHRASES_KEY = "phrases";
    // Only phrases that map onto an SM custom message; the manual reset line is skipped because it takes a player name.
    private static final Map<String, String> DEFAULT_PHRASES = Map.of(
            "mineAutoResetBroadcast", "&f[&4MRL&f] &c%0% &dhas been reset automatically!",
            "mineWarningBroadcast", "&f[&4MRL&f] &c%0% &dwill reset in &5%1% &dminute(s)!");

    /**
     * Reads MRL's global broadcast flags and customized phrases once for all mines in a migration.
     * Missing files use the original plugin's defaults.
     */
    @Override
    public Map<?, ?> readConfiguration(Path dataFolder) throws IOException {
        Map<Object, Object> values = new LinkedHashMap<>();
        Path config = dataFolder.resolve("config.yml");
        if (Files.exists(config)) {
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                values.putAll(readDocument(reader));
            }
            flag(values, "broadcast-nearby-only", false);
            flag(values, "broadcast-in-world-only", false);
        }
        Map<String, String> phrases = readPhrases(dataFolder.resolve("phrases.properties"));
        if (!phrases.isEmpty()) values.put(PHRASES_KEY, phrases);
        return values;
    }

    /**
     * Reads the broadcast lines a server customized in phrases.properties.
     * Lines that still match MineResetLite's defaults are not imported.
     */
    private static Map<String, String> readPhrases(Path file) throws IOException {
        if (Files.notExists(file)) return Map.of();
        byte[] bytes = Files.readAllBytes(file);
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(new ByteArrayInputStream(bytes), charset(bytes))) {
            properties.load(reader);
        }
        Map<String, String> phrases = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : DEFAULT_PHRASES.entrySet()) {
            String value = properties.getProperty(entry.getKey());
            if (value != null && !value.isBlank() && !value.equals(entry.getValue())) {
                phrases.put(entry.getKey(), value);
            }
        }
        return phrases;
    }

    /**
     * MRL loads phrases.properties as ISO 8859-1, but servers often save it as UTF-8.
     * Valid UTF-8 is preferred, with the JDK default as a fallback.
     */
    private static Charset charset(byte[] bytes) {
        try {
            StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes));
            return StandardCharsets.UTF_8;
        } catch (CharacterCodingException exception) {
            return StandardCharsets.ISO_8859_1;
        }
    }

    /**
     * Converts an MRL broadcast phrase into a SuperMines custom message.
     * MRL messages are global, so every imported mine receives the same text.
     */
    private static String phrase(Map<?, ?> config, String key, boolean warning) {
        if (!(config.get(PHRASES_KEY) instanceof Map<?, ?> phrases)) return null;
        Object value = phrases.get(key);
        if (value == null) return null;
        String message = value.toString();
        if (message.isBlank()) return null;
        message = message.replace("%0%", "%displayName%");
        if (warning) message = message.replace("%1%", "%time%");
        return message;
    }

    @Override
    protected MineData readMine(Map<?, ?> root, Map<?, ?> config) {
        Map<?, ?> mine = map(root.get("mine"), "mine");
        String id = id(mine);
        String world = text(mine, "world", null);
        Position pos1 =
                new Position(world, coordinate(mine, "minX"), coordinate(mine, "minY"), coordinate(mine, "minZ"), 0, 0);
        Position pos2 =
                new Position(world, coordinate(mine, "maxX"), coordinate(mine, "maxY"), coordinate(mine, "maxZ"), 0, 0);
        Map<String, Double> blocks = new LinkedHashMap<>();
        Map<?, ?> composition = map(mine.get("composition"), "composition");
        double total = 0;
        for (Map.Entry<?, ?> entry : composition.entrySet()) {
            double weight = number(entry.getValue(), "composition weight");
            addBlock(blocks, entry.getKey().toString(), weight);
            total += weight;
        }
        if (!Double.isFinite(total)) throw new IllegalArgumentException("Composition total is not finite");
        // MineResetLite stores fractions and pads an incomplete composition with air.
        if (total < 1) blocks.merge("minecraft:air", 1 - total, Double::sum);
        int seconds = seconds(value(mine, "resetDelay", 0), 60);
        List<String> notes = new ArrayList<>();
        String surface = text(mine, "surface", "");
        if (number(value(mine, "resetPercent", -1), "resetPercent") > 0) addNote(notes, "percentage-reset");
        if (mine.get("structure") instanceof List<?> structure && !structure.isEmpty()) addNote(notes, "structure");
        Position teleport = optionalPosition(mine.get("teleportLocation"), world);
        if (teleport == null && mine.containsKey("tpY") && coordinate(mine, "tpY") != -Integer.MAX_VALUE) {
            teleport = new Position(
                    world,
                    coordinate(mine, "tpX"),
                    coordinate(mine, "tpY"),
                    coordinate(mine, "tpZ"),
                    (float) number(value(mine, "tpYaw", 0), "tpYaw"),
                    (float) number(value(mine, "tpPitch", 0), "tpPitch"));
        }
        MessageBroadcastMode mode = messageMode(mine, config);
        var resetWarnings = warnings(mine.get("resetWarnings"), 60, seconds);
        if (mode == MessageBroadcastMode.SILENT && !resetWarnings.isEmpty()) addNote(notes, "silent-warnings");
        String customResetMessage = phrase(config, "mineAutoResetBroadcast", false);
        String customWarningMessage = phrase(config, "mineWarningBroadcast", true);
        return new MineData(
                id,
                world,
                pos1,
                pos2,
                blocks,
                seconds,
                flag(mine, "fillMode", false),
                teleport,
                surface.isEmpty() ? null : surface,
                resetWarnings,
                mode,
                customResetMessage,
                customWarningMessage,
                notes);
    }

    private static MessageBroadcastMode messageMode(Map<?, ?> mine, Map<?, ?> config) {
        if (flag(mine, "isSilent", false)) return MessageBroadcastMode.SILENT;
        // MRL's "nearby" option checks mine boundaries and takes priority over the world flag.
        if (flag(config, "broadcast-nearby-only", false)) return MessageBroadcastMode.IN_MINE;
        if (flag(config, "broadcast-in-world-only", false)) return MessageBroadcastMode.IN_WORLD;
        return MessageBroadcastMode.ALL;
    }
}
