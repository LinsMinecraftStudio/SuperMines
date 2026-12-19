package io.github.lijinhong11.supermines.managers;

import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import io.github.lijinhong11.mittellib.iface.block.PackedBlock;
import io.github.lijinhong11.mittellib.math.*;
import io.github.lijinhong11.mittellib.utils.random.WeightedRandomMap;
import io.github.lijinhong11.supermines.SuperMines;
import io.github.lijinhong11.supermines.api.events.MineCreateEvent;
import io.github.lijinhong11.supermines.api.events.MineRemoveEvent;
import io.github.lijinhong11.supermines.api.iface.IGenerateCondition;
import io.github.lijinhong11.supermines.api.mine.MessageBroadcastMode;
import io.github.lijinhong11.supermines.api.mine.Mine;
import io.github.lijinhong11.supermines.api.mine.Treasure;
import io.github.lijinhong11.supermines.api.mine.generation.BlockSpawnEntry;
import io.github.lijinhong11.supermines.api.mine.generation.conditions.ConditionLoader;
import io.github.lijinhong11.supermines.managers.abstracts.AbstractFileObjectManager;
import io.github.lijinhong11.supermines.utils.MineBlocks;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MineManager extends AbstractFileObjectManager<Mine> {
    private final Map<String, Mine> mines = new ConcurrentHashMap<>();
    private final Set<String> deferredMineIds = ConcurrentHashMap.newKeySet();

    public MineManager() {
        super("data/mines.yml");

        load();
    }

    private void load() {
        for (Mine object : super.getAll()) {
            if (object == null) continue;
            mines.put(object.getId(), object);
        }
    }

    public synchronized void reloadData() {
        mines.clear();
        deferredMineIds.clear();
        reloadConfiguration();
        load();
    }

    @Override
    protected Mine getObject(@NotNull ConfigurationSection section) {
        String id = section.getCurrentPath();
        String displayName = section.getString("displayName", id);
        String worldName = section.getString("world");
        int regenerateSeconds = section.getInt("regenerateSeconds", 0);
        boolean onlyFillAirWhenRegenerate = section.getBoolean("onlyFillAirWhenRegenerate", false);
        Material displayIcon = Material.getMaterial(section.getString("displayIcon", "STONE"));
        int requiredRankLevel = section.getInt("requiredRankLevel", 1);
        Location loc = section.getLocation("teleportLocation");
        Location locWhenReset = section.getLocation("teleportLocationWhenReset");

        if (id == null) {
            return null;
        }

        if (Strings.isNullOrEmpty(worldName)) {
            return null;
        }

        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            deferredMineIds.add(id);
            SuperMines.getInstance()
                    .getLogger()
                    .warning("Deferring mine '%s': world '%s' is not loaded".formatted(id, worldName));
            return null;
        }

        if (displayIcon == null) {
            return null;
        }

        if (regenerateSeconds < 0) {
            regenerateSeconds = 3600;
            section.set("regenerateSeconds", regenerateSeconds);
        }

        AreaOfBlocks area;
        String areaType = section.getString("areaType", "CUBOID");
        if ("SPHERE".equalsIgnoreCase(areaType)) {
            ConfigurationSection centerSec = section.getConfigurationSection("center");
            int radius = section.getInt("radius", 0);
            if (centerSec == null || radius <= 0) {
                return null;
            }
            BlockPos center = new BlockPos(centerSec.getInt("x"), centerSec.getInt("y"), centerSec.getInt("z"));
            area = new SphereArea(center, radius);
        } else {
            ConfigurationSection pos1 = section.getConfigurationSection("pos1");
            ConfigurationSection pos2 = section.getConfigurationSection("pos2");
            if (pos1 == null || pos2 == null) {
                return null;
            }
            BlockPos blockPos1 = new BlockPos(pos1.getInt("x"), pos1.getInt("y"), pos1.getInt("z"));
            BlockPos blockPos2 = new BlockPos(pos2.getInt("x"), pos2.getInt("y"), pos2.getInt("z"));
            area = new CuboidArea(blockPos1, blockPos2);
        }

        WeightedRandomMap<BlockSpawnEntry> blockSpawnEntries = new WeightedRandomMap<>();

        ConfigurationSection blockSpawn = section.getConfigurationSection("blockSpawnEntries");
        if (blockSpawn != null) {
            for (String m : blockSpawn.getKeys(false)) {
                PackedBlock block = MineBlocks.resolve(m);
                if (block == null) {
                    continue;
                }

                ConfigurationSection entrySection = blockSpawn.getConfigurationSection(m);
                if (entrySection == null) {
                    double legacyWeight = blockSpawn.getDouble(m, 1);
                    if (Double.isFinite(legacyWeight) && legacyWeight > 0) {
                        blockSpawnEntries.put(new BlockSpawnEntry(block), legacyWeight);
                    }
                    continue;
                }

                double weight = entrySection.getDouble("weight", 1);
                if (!Double.isFinite(weight) || weight <= 0) continue;
                Set<IGenerateCondition> conditions = new HashSet<>();
                ConfigurationSection condSection = entrySection.getConfigurationSection("conditions");
                if (condSection != null) {
                    for (String key : condSection.getKeys(false)) {
                        ConfigurationSection cond = condSection.getConfigurationSection(key);
                        if (cond != null) {
                            try {
                                conditions.add(ConditionLoader.deserialize(cond));
                            } catch (IllegalArgumentException ex) {
                                SuperMines.getInstance()
                                        .getLogger()
                                        .warning("Skipping invalid condition at '%s': %s"
                                                .formatted(cond.getCurrentPath(), ex.getMessage()));
                            }
                        }
                    }
                }

                blockSpawnEntries.put(new BlockSpawnEntry(block, conditions), weight);
            }
        }

        List<String> treasures = section.getStringList("treasures");
        List<Treasure> treasureList = new ArrayList<>(treasures.stream()
                .filter(treasure ->
                        SuperMines.getInstance().getTreasureManager().getTreasure(treasure) != null)
                .map(t -> SuperMines.getInstance().getTreasureManager().getTreasure(t))
                .toList());

        Set<String> allowedRankIds = new HashSet<>();
        if (section.contains("allowedRankIds")) {
            allowedRankIds.addAll(section.getStringList("allowedRankIds"));
        }

        Map<Integer, Component> resetWarningSeconds = new HashMap<>();
        if (section.contains("resetWarningSeconds")) {
            for (int second : section.getIntegerList("resetWarningSeconds")) {
                resetWarningSeconds.put(second, null);
            }
        }
        ConfigurationSection warningMessageSection = section.getConfigurationSection("resetWarningMessages");
        if (warningMessageSection != null) {
            for (String key : warningMessageSection.getKeys(false)) {
                int second;
                try {
                    second = Integer.parseInt(key);
                } catch (NumberFormatException exception) {
                    SuperMines.getInstance()
                            .getLogger()
                            .warning("Skipping invalid warning message second '%s' in mine '%s'".formatted(key, id));
                    continue;
                }
                String message = warningMessageSection.getString(key);
                if (!Strings.isNullOrEmpty(message)) {
                    resetWarningSeconds.put(second, MiniMessage.miniMessage().deserialize(message));
                }
            }
        }

        Mine mine = new Mine(
                id,
                MiniMessage.miniMessage().deserialize(displayName),
                displayIcon,
                world,
                area,
                blockSpawnEntries,
                regenerateSeconds,
                onlyFillAirWhenRegenerate,
                treasureList,
                requiredRankLevel,
                allowedRankIds,
                loc,
                locWhenReset,
                resetWarningSeconds);
        mine.setAutoPickup(section.getBoolean("autoPickup", false));
        String customResetMessage = section.getString("customResetMessage");
        if (!Strings.isNullOrEmpty(customResetMessage)) {
            mine.setCustomResetMessage(MiniMessage.miniMessage().deserialize(customResetMessage));
        }
        mine.setMessageBroadcastMode(MessageBroadcastMode.fromConfig(
                section.contains("messageBroadcastMode")
                        ? section.get("messageBroadcastMode")
                        : section.get("broadcastResetMessages"),
                mine.getMessageBroadcastMode()));
        return mine;
    }

    @Override
    protected void putObject(@NotNull ConfigurationSection section, Mine object) {
        section.set("displayName", MiniMessage.miniMessage().serialize(object.getDisplayName()));
        section.set("world", object.getWorld().getName());
        AreaOfBlocks area = object.getArea();
        if (area instanceof SphereArea(BlockPos center, int radius)) {
            section.set("areaType", AreaType.SPHERE.toString());
            center.write(section.createSection("center"));
            section.set("radius", radius);
        } else if (area instanceof CuboidArea(BlockPos pos1, BlockPos pos2)) {
            section.set("areaType", AreaType.CUBOID.toString());
            pos1.write(section.createSection("pos1"));
            pos2.write(section.createSection("pos2"));
        }
        section.set("regenerateSeconds", object.getRegenerateSeconds());
        section.set("onlyFillAirWhenRegenerate", object.isOnlyFillAirWhenRegenerate());
        section.set("autoPickup", object.isAutoPickup());
        section.set("messageBroadcastMode", object.getMessageBroadcastMode().name());
        section.set("displayIcon", object.getDisplayIcon().toString());
        section.set("requiredRankLevel", object.getRequiredRankLevel());
        section.set("allowedRankIds", object.getAllowedRankIds().stream().toList());
        section.set(
                "resetWarningSeconds",
                object.getWarningSeconds().stream().sorted().toList());

        Component customResetMessage = object.getCustomResetMessage();
        if (customResetMessage == null) {
            section.set("customResetMessage", null);
        } else {
            section.set("customResetMessage", MiniMessage.miniMessage().serialize(customResetMessage));
        }

        ConfigurationSection warningMessages = section.createSection("resetWarningMessages");
        for (int second : new TreeSet<>(object.getWarningSeconds())) {
            Component message = object.getCustomWarningMessage(second);
            if (message != null) {
                warningMessages.set(
                        String.valueOf(second), MiniMessage.miniMessage().serialize(message));
            }
        }

        List<String> treasures = new ArrayList<>();
        for (Treasure treasure : object.getTreasures()) {
            treasures.add(treasure.getId());
        }
        section.set("treasures", treasures);

        ConfigurationSection blockSpawn = section.createSection("blockSpawnEntries");
        for (Map.Entry<BlockSpawnEntry, Double> entry :
                object.getBlockSpawnEntries().object2DoubleEntrySet()) {
            BlockSpawnEntry spawnEntry = entry.getKey();
            ConfigurationSection child = blockSpawn.createSection(spawnEntry.getId());
            child.set("weight", entry.getValue());

            Set<IGenerateCondition> conditions = spawnEntry.getConditions();
            if (!conditions.isEmpty()) {
                ConfigurationSection condSection = child.createSection("conditions");
                int i = 0;
                for (IGenerateCondition condition : conditions) {
                    ConfigurationSection cond = condSection.createSection(String.valueOf(i++));
                    cond.set("condition", condition.key());
                    condition.write(cond);
                }
            }
        }

        if (object.getTeleportLocation() != null) {
            section.set("teleportLocation", object.getTeleportLocation());
        }

        if (object.getTeleportLocationWhenReset() != null) {
            section.set("teleportLocationWhenReset", object.getTeleportLocationWhenReset());
        }
    }

    @Override
    public void saveAndClose() {
        for (Mine mine : mines.values()) {
            super.putObject(mine.getId(), mine);
        }
    }

    public void addMine(@NotNull Mine mine) {
        tryAddMine(mine);
    }

    public void saveMine(@NotNull Mine mine) {
        Preconditions.checkArgument(mines.get(mine.getId()) == mine, "mine is not managed by this manager");
        super.putObject(mine.getId(), mine);
    }

    public synchronized void loadDeferredMines(@NotNull World world) {
        for (String id : Set.copyOf(deferredMineIds)) {
            ConfigurationSection section = getConfigSection(id);
            if (section == null || !world.getName().equals(section.getString("world"))) continue;

            Mine mine = super.getObject(id);
            if (mine == null || mine.getWorld() != world) continue;

            mines.put(id, mine);
            deferredMineIds.remove(id);
            SuperMines.getInstance().getTaskMaker().startMineTasks(mine);
            SuperMines.getInstance().getLogger().info("Loaded deferred mine '" + id + "'");
        }
    }

    public synchronized void unloadWorld(@NotNull World world) {
        for (Mine mine : List.copyOf(mines.values())) {
            if (mine.getWorld() != world) continue;

            super.putObject(mine.getId(), mine);
            SuperMines.getInstance().getTaskMaker().cancelMineResetTask(mine);
            mines.remove(mine.getId(), mine);
            deferredMineIds.add(mine.getId());
        }
    }

    private @Nullable ConfigurationSection getConfigSection(String id) {
        return super.getConfigurationSection(id);
    }

    public boolean tryAddMine(@NotNull Mine mine) {
        Preconditions.checkNotNull(mine, "mine cannot be null");

        if (mines.containsKey(mine.getId())) {
            throw new IllegalArgumentException("mine with ID " + mine.getId() + " already exists");
        }

        MineCreateEvent event = new MineCreateEvent(mine);
        event.callEvent();
        if (event.isCancelled()) {
            return false;
        }

        mines.put(mine.getId(), mine);
        super.putObject(mine.getId(), mine);
        return true;
    }

    /**
     * Includes saved mines whose worlds have not loaded yet.
     */
    public boolean hasMine(@NotNull String id) {
        return mines.containsKey(id) || getConfigSection(id) != null;
    }

    public synchronized boolean importMine(@NotNull Mine mine) throws IOException {
        Preconditions.checkArgument(!hasMine(mine.getId()), "mine with ID %s already exists", mine.getId());
        MineCreateEvent event = new MineCreateEvent(mine);
        event.callEvent();
        if (event.isCancelled()) return false;

        putImportedObject(mine.getId(), mine);
        mines.put(mine.getId(), mine);
        return true;
    }

    public @Nullable Mine getMine(@Nullable String id) {
        if (id == null) {
            return null;
        }

        return mines.get(id);
    }

    public @Nullable Mine getMine(@NotNull Location loc) {
        for (Mine mine : mines.values()) {
            boolean sameWorld = mine.getWorld() == loc.getWorld();
            boolean contains = mine.getArea().contains(BlockPos.fromLocation(loc));
            if (sameWorld && contains) {
                return mine;
            }
        }

        return null;
    }

    public void removeMine(@NotNull String id) {
        tryRemoveMine(id);
    }

    public boolean tryRemoveMine(@NotNull String id) {
        Preconditions.checkArgument(!Strings.isNullOrEmpty(id), "mine ID cannot be null or empty");

        Mine mine = mines.get(id);
        if (mine == null) {
            return false;
        }

        MineRemoveEvent event = new MineRemoveEvent(mine);
        event.callEvent();
        if (event.isCancelled()) {
            return false;
        }

        SuperMines.getInstance().getTaskMaker().cancelMineResetTask(mine);
        mines.remove(id);
        super.remove(id);
        return true;
    }

    public Collection<Mine> getAllMines() {
        return List.copyOf(mines.values());
    }

    public Set<String> getAllMineIds() {
        return Set.copyOf(mines.keySet());
    }
}
