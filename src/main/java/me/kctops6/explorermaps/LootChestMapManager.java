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
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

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

        public static LootMapRule load(CompoundTag tag) {
            return new LootMapRule(
                    tag.getString("id"),
                    new ResourceLocation(tag.getString("lootTable")),
                    new ResourceLocation(tag.getString("structure")),
                    tag.getByte("scale"),
                    ExplorerMapManager.parseDecorationType(tag.getString("decoration")),
                    tag.contains("displayName") ? tag.getString("displayName") : null,
                    tag.contains("chance") ? tag.getFloat("chance") : 1.0f
            );
        }
    }

    private final Map<String, LootMapRule> rules = new ConcurrentHashMap<>();

    public static LootChestMapManager get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(LootChestMapManager::load, LootChestMapManager::new, DATA_NAME);
    }

    public LootChestMapManager() {}

    public static LootChestMapManager load(CompoundTag tag) {
        LootChestMapManager manager = new LootChestMapManager();
        ListTag list = tag.getList("rules", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            LootMapRule rule = LootMapRule.load(list.getCompound(i));
            manager.rules.put(rule.id(), rule);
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
        return Collections.unmodifiableCollection(rules.values());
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
    public static ItemStack createMapFromRule(ServerLevel level, BlockPos origin, LootMapRule rule) {
        Component name = rule.displayName() != null ? Component.literal(rule.displayName()) : null;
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