
package me.kctops6.explorermaps;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.maps.MapDecoration;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class LootChestMapManager extends SavedData {

    private static final String DATA_NAME = "explorermaps_loot_rules";

    public record LootMapRule(
            String id,
            ResourceLocation lootTable,
            ResourceLocation structure,
            byte scale,
            MapDecoration.Type decoration,
            @Nullable String displayName,
            float chance
    ) {

        public LootMapRule {

            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Loot map rule ID cannot be empty.");
            }

            id = id.trim();

            Objects.requireNonNull(lootTable, "Loot table cannot be null.");
            Objects.requireNonNull(structure, "Structure cannot be null.");
            Objects.requireNonNull(decoration, "Decoration cannot be null.");

            scale = (byte) Math.max(0, Math.min(4, scale));

            if (!Float.isFinite(chance) || chance < 0.0F || chance > 1.0F) {
                throw new IllegalArgumentException("Loot map chance must be between 0.0 and 1.0.");
            }
        }

        public CompoundTag save() {

            CompoundTag tag = new CompoundTag();

            tag.putString("id", id);
            tag.putString("lootTable", lootTable.toString());
            tag.putString("structure", structure.toString());
            tag.putByte("scale", scale);
            tag.putString("decoration", decoration.name());

            if (displayName != null) {
                tag.putString("displayName", displayName);
            }

            tag.putFloat("chance", chance);

            return tag;
        }

        @Nullable
        public static LootMapRule load(CompoundTag tag) {

            String id = tag.getString("id");

            ResourceLocation lootTable = ResourceLocation.tryParse(
                    tag.getString("lootTable")
            );

            ResourceLocation structure = ResourceLocation.tryParse(
                    tag.getString("structure")
            );

            if (id.isBlank() || lootTable == null || structure == null) {
                return null;
            }

            String decorationName = tag.contains("decoration", Tag.TAG_STRING)
                    ? tag.getString("decoration")
                    : "RED_X";

            MapDecoration.Type decoration =
                    ExplorerMapManager.parseDecorationType(decorationName);

            String displayName = tag.contains("displayName", Tag.TAG_STRING)
                    ? tag.getString("displayName")
                    : null;

            float chance = tag.contains("chance", Tag.TAG_FLOAT)
                    ? tag.getFloat("chance")
                    : 1.0F;

            if (!Float.isFinite(chance) || chance < 0.0F || chance > 1.0F) {
                return null;
            }

            try {

                return new LootMapRule(
                        id,
                        lootTable,
                        structure,
                        tag.getByte("scale"),
                        decoration,
                        displayName,
                        chance
                );

            } catch (IllegalArgumentException exception) {

                ExplorerMaps.LOGGER.warn(
                        "Skipping invalid ExplorerMaps loot rule '{}': {}",
                        id,
                        exception.getMessage()
                );

                return null;
            }
        }
    }

    private final Map<String, LootMapRule> rules = new TreeMap<>();

    public static LootChestMapManager get(ServerLevel level) {

        return level.getServer()
                .overworld()
                .getDataStorage()
                .computeIfAbsent(
                        LootChestMapManager::load,
                        LootChestMapManager::new,
                        DATA_NAME
                );
    }

    public LootChestMapManager() {}

    public static LootChestMapManager load(CompoundTag tag) {

        LootChestMapManager manager = new LootChestMapManager();

        ListTag list = tag.getList(
                "rules",
                Tag.TAG_COMPOUND
        );

        for (int i = 0; i < list.size(); i++) {

            LootMapRule rule = LootMapRule.load(
                    list.getCompound(i)
            );

            if (rule != null) {

                LootMapRule previous = manager.rules.put(
                        rule.id(),
                        rule
                );

                if (previous != null) {
                    ExplorerMaps.LOGGER.warn(
                            "Duplicate ExplorerMaps loot rule ID '{}'. The latest entry will be used.",
                            rule.id()
                    );
                }
            }
        }

        return manager;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {

        ListTag list = new ListTag();

        for (LootMapRule rule : rules.values()) {
            list.add(rule.save());
        }

        tag.put("rules", list);

        return tag;
    }

    public void addRule(LootMapRule rule) {

        Objects.requireNonNull(rule, "Loot map rule cannot be null.");

        rules.put(rule.id(), rule);

        setDirty();
    }

    public boolean removeRule(String id) {

        boolean removed = rules.remove(id) != null;

        if (removed) {
            setDirty();
        }

        return removed;
    }

    public Collection<LootMapRule> getAllRules() {

        return List.copyOf(rules.values());
    }

    public List<LootMapRule> getRulesForTable(ResourceLocation tableId) {

        List<LootMapRule> matched = new ArrayList<>();

        for (LootMapRule rule : rules.values()) {

            if (rule.lootTable().equals(tableId)) {
                matched.add(rule);
            }
        }

        return matched;
    }

    @Nullable
    public static ItemStack createMapFromRule(
            ServerLevel level,
            BlockPos origin,
            LootMapRule rule
    ) {

        Component name = rule.displayName() != null
                ? Component.literal(rule.displayName())
                : null;

        return ExplorerMapManager.createStructureMap(
                level,
                origin,
                rule.structure(),
                rule.scale(),
                rule.id(),
                rule.decoration(),
                name
        );
    }
}
