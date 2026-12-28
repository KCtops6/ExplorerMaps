
package me.kctops6.explorermaps;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ExplorerMapManager {

    private static final String TARGET_IDS_TAG = "ExplorerMapTargetIds";

    private static final String MAP_DATA_DECORATIONS = "Decorations";

    private static final String MAP_ID_TAG = "map";

    public static ItemStack createExplorerMap(
            ServerLevel level,
            int centerX,
            int centerZ,
            byte scale,
            String markerId,
            MapDecoration.Type decorationType,
            @Nullable Component displayName
    ) {

        byte clampedScale = (byte) Math.max(0, Math.min(4, scale));

        ItemStack stack = MapItem.create(
                level,
                centerX,
                centerZ,
                clampedScale,
                true,
                true
        );

        MapItem.renderBiomePreviewMap(level, stack);

        MapItemSavedData.addTargetDecoration(
                stack,
                new BlockPos(centerX, level.getSeaLevel(), centerZ),
                markerId,
                decorationType
        );

        MapItemSavedData data = MapItem.getSavedData(stack, level);

        if (data != null) {
            data.setDirty();
        }

        recordTargetId(stack, markerId);

        if (displayName != null) {
            stack.setHoverName(displayName);
        }

        return stack;
    }

    @Nullable
    public static ItemStack createStructureMap(
            ServerLevel level,
            BlockPos origin,
            ResourceLocation structureId,
            byte scale,
            String markerId,
            MapDecoration.Type decorationType,
            @Nullable Component displayName
    ) {

        var structureRegistry = level.registryAccess()
                .registryOrThrow(Registries.STRUCTURE);

        ResourceKey<Structure> key = ResourceKey.create(
                Registries.STRUCTURE,
                structureId
        );

        Optional<Holder.Reference<Structure>> holderOpt =
                structureRegistry.getHolder(key);

        if (holderOpt.isEmpty()) {
            return null;
        }

        HolderSet<Structure> holderSet = HolderSet.direct(holderOpt.get());

        var result = level.getChunkSource()
                .getGenerator()
                .findNearestMapStructure(
                        level,
                        holderSet,
                        origin,
                        Config.structureSearchRadius,
                        false
                );

        if (result == null) {
            return null;
        }

        BlockPos targetPos = result.getFirst();

        Component resolvedName = displayName != null
                ? displayName
                : Component.literal(structureId.getPath() + " Map");

        return createExplorerMap(
                level,
                targetPos.getX(),
                targetPos.getZ(),
                scale,
                markerId,
                decorationType,
                resolvedName
        );
    }

    public static boolean upsertTargetDecoration(
            ServerLevel level,
            ItemStack stack,
            String markerId,
            int targetX,
            int targetZ,
            MapDecoration.Type decorationType,
            @Nullable Component displayName
    ) {

        if (!isMapItem(stack) || !isValidMarkerId(markerId)) {
            return false;
        }

        Integer mapId = MapItem.getMapId(stack);

        if (mapId == null) {

            ItemStack initialized = MapItem.create(
                    level,
                    targetX,
                    targetZ,
                    (byte) Config.defaultScale,
                    true,
                    true
            );

            Integer newId = MapItem.getMapId(initialized);

            if (newId == null) {
                return false;
            }

            stack.getOrCreateTag().putInt(MAP_ID_TAG, newId);

            mapId = newId;
        }

        String savedId = MapItem.makeKey(mapId);

        MapItemSavedData data = level.getMapData(savedId);

        if (data == null) {
            return false;
        }

        BlockPos pos = new BlockPos(
                targetX,
                level.getSeaLevel(),
                targetZ
        );

        MapItemSavedData.addTargetDecoration(
                stack,
                pos,
                markerId,
                decorationType
        );

        data.setDirty();

        recordTargetId(stack, markerId);

        if (displayName != null) {
            stack.setHoverName(displayName);
        }

        return true;
    }

    public static boolean removeTargetDecoration(
            ServerLevel level,
            ItemStack stack,
            String markerId
    ) {

        if (!isMapItem(stack) || !isRecordedTargetId(stack, markerId)) {
            return false;
        }

        return removeDecorations(level, stack, List.of(markerId)) > 0;
    }

    public static int clearTargetDecorations(
            ServerLevel level,
            ItemStack stack
    ) {

        if (!isMapItem(stack)) {
            return 0;
        }

        List<String> markerIds = getRecordedTargetIds(stack);

        if (markerIds.isEmpty()) {
            return 0;
        }

        int removed = removeDecorations(level, stack, markerIds);

        stack.removeTagKey(TARGET_IDS_TAG);

        return removed;
    }

    private static int removeDecorations(
            ServerLevel level,
            ItemStack stack,
            List<String> markerIds
    ) {

        Integer mapId = MapItem.getMapId(stack);

        if (mapId == null) {
            return 0;
        }

        String savedId = MapItem.makeKey(mapId);

        MapItemSavedData data = level.getMapData(savedId);

        if (data == null) {
            return 0;
        }

        CompoundTag dataTag = data.save(new CompoundTag());

        ListTag decorations = dataTag.getList(
                MAP_DATA_DECORATIONS,
                Tag.TAG_COMPOUND
        );

        int removed = 0;

        for (int i = decorations.size() - 1; i >= 0; i--) {

            CompoundTag entry = decorations.getCompound(i);

            String decorationId = entry.getString("id");

            if (markerIds.contains(decorationId)) {
                decorations.remove(i);
                removed++;
            }
        }

        if (removed <= 0) {
            return 0;
        }

        // MapItemSavedData.load is a static factory.
        // Its return value must replace the existing map data.

        MapItemSavedData updatedData = MapItemSavedData.load(dataTag);

        if (updatedData == null) {
            return 0;
        }

        updatedData.setDirty();

        level.setMapData(savedId, updatedData);

        for (String markerId : markerIds) {
            removeRecordedTargetId(stack, markerId);
        }

        return removed;
    }

    private static List<String> getRecordedTargetIds(ItemStack stack) {

        List<String> ids = new ArrayList<>();

        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(TARGET_IDS_TAG, Tag.TAG_LIST)) {
            return ids;
        }

        ListTag list = tag.getList(
                TARGET_IDS_TAG,
                Tag.TAG_STRING
        );

        for (int i = 0; i < list.size(); i++) {

            String id = list.getString(i);

            if (isValidMarkerId(id) && !ids.contains(id)) {
                ids.add(id);
            }
        }

        return ids;
    }

    private static boolean isRecordedTargetId(
            ItemStack stack,
            String markerId
    ) {

        return getRecordedTargetIds(stack).contains(markerId);
    }

    public static boolean isMapItem(ItemStack stack) {

        return !stack.isEmpty()
                && (stack.is(Items.FILLED_MAP) || stack.getItem() instanceof MapItem);
    }

    public static boolean isValidMarkerId(String markerId) {

        return markerId != null
                && !markerId.isBlank()
                && markerId.length() <= 128;
    }

    public static boolean isValidDecorationType(String raw) {

        if (raw == null || raw.isBlank()) {
            return false;
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);

        for (MapDecoration.Type type : MapDecoration.Type.values()) {

            if (type.name().equals(normalized)) {
                return true;
            }
        }

        return false;
    }

    public static MapDecoration.Type parseDecorationType(String raw) {

        if (raw == null) {
            return MapDecoration.Type.RED_X;
        }

        String normalized = raw.trim().toUpperCase(Locale.ROOT);

        for (MapDecoration.Type type : MapDecoration.Type.values()) {

            if (type.name().equals(normalized)) {
                return type;
            }
        }

        return MapDecoration.Type.RED_X;
    }

    private static void recordTargetId(
            ItemStack stack,
            String markerId
    ) {

        if (!isValidMarkerId(markerId)) {
            return;
        }

        CompoundTag tag = stack.getOrCreateTag();

        ListTag list = tag.getList(
                TARGET_IDS_TAG,
                Tag.TAG_STRING
        );

        for (int i = 0; i < list.size(); i++) {

            if (markerId.equals(list.getString(i))) {
                return;
            }
        }

        list.add(StringTag.valueOf(markerId));

        tag.put(TARGET_IDS_TAG, list);
    }

    private static void removeRecordedTargetId(
            ItemStack stack,
            String markerId
    ) {

        CompoundTag tag = stack.getTag();

        if (tag == null || !tag.contains(TARGET_IDS_TAG, Tag.TAG_LIST)) {
            return;
        }

        ListTag list = tag.getList(
                TARGET_IDS_TAG,
                Tag.TAG_STRING
        );

        for (int i = list.size() - 1; i >= 0; i--) {

            if (markerId.equals(list.getString(i))) {
                list.remove(i);
            }
        }

        if (list.isEmpty()) {
            tag.remove(TARGET_IDS_TAG);
        } else {
            tag.put(TARGET_IDS_TAG, list);
        }
    }
}
