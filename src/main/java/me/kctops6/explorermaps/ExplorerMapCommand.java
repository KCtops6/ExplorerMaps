package me.kctops6.explorermaps;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.storage.loot.LootDataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class ExplorerMapCommand {

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_STRUCTURES = (ctx, builder) -> {
        var registry = ctx.getSource().getServer().registryAccess().registryOrThrow(Registries.STRUCTURE);
        return SharedSuggestionProvider.suggestResource(registry.keySet(), builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_LOOT_TABLES = (ctx, builder) -> {
        var tables = ctx.getSource().getServer().getLootData().getKeys(LootDataType.TABLE);
        return SharedSuggestionProvider.suggestResource(tables, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_DECORATIONS = (ctx, builder) -> {
        List<String> names = Arrays.stream(MapDecoration.Type.values())
                .map(type -> type.name().toLowerCase(Locale.ROOT))
                .toList();
        return SharedSuggestionProvider.suggest(names, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_MARKER_IDS = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            ItemStack held = player.getMainHandItem();
            CompoundTag tag = held.getTag();
            if (tag != null && tag.contains("ExplorerMapTargetIds", Tag.TAG_LIST)) {
                ListTag list = tag.getList("ExplorerMapTargetIds", Tag.TAG_STRING);
                for (int i = 0; i < list.size(); i++) {
                    ids.add(list.getString(i));
                }
            }
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    private static final SuggestionProvider<CommandSourceStack> SUGGEST_REMOVE_IDS = (ctx, builder) -> {
        List<String> ids = new ArrayList<>();
        ids.add("all");
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            ItemStack held = player.getMainHandItem();
            CompoundTag tag = held.getTag();
            if (tag != null && tag.contains("ExplorerMapTargetIds", Tag.TAG_LIST)) {
                ListTag list = tag.getList("ExplorerMapTargetIds", Tag.TAG_STRING);
                for (int i = 0; i < list.size(); i++) {
                    ids.add(list.getString(i));
                }
            }
        }
        return SharedSuggestionProvider.suggest(ids, builder);
    };

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("explorermap")
                        .requires(source -> source.hasPermission(2))

                        // /explorermap help
                        .then(Commands.literal("help")
                                .executes(ctx -> showHelp(ctx.getSource()))
                        )

                        // /explorermap add <x> <z> [scale] [decoration] [name]
                        .then(Commands.literal("add")
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> addMap(
                                                        ctx.getSource(),
                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                        IntegerArgumentType.getInteger(ctx, "z"),
                                                        Config.defaultScale,
                                                        "target_1",
                                                        ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                        null
                                                ))
                                                .then(Commands.argument("scale", IntegerArgumentType.integer(0, 4))
                                                        .executes(ctx -> addMap(
                                                                ctx.getSource(),
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                IntegerArgumentType.getInteger(ctx, "scale"),
                                                                "target_1",
                                                                ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                                null
                                                        ))
                                                        .then(Commands.argument("decoration", StringArgumentType.word())
                                                                .suggests(SUGGEST_DECORATIONS)
                                                                .executes(ctx -> addMap(
                                                                        ctx.getSource(),
                                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                                        IntegerArgumentType.getInteger(ctx, "z"),
                                                                        IntegerArgumentType.getInteger(ctx, "scale"),
                                                                        "target_1",
                                                                        ExplorerMapManager.parseDecorationType(
                                                                                StringArgumentType.getString(ctx, "decoration")
                                                                        ),
                                                                        null
                                                                ))
                                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                                        .executes(ctx -> addMap(
                                                                                ctx.getSource(),
                                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                                IntegerArgumentType.getInteger(ctx, "scale"),
                                                                                "target_1",
                                                                                ExplorerMapManager.parseDecorationType(
                                                                                        StringArgumentType.getString(ctx, "decoration")
                                                                                ),
                                                                                Component.literal(StringArgumentType.getString(ctx, "name"))
                                                                        ))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )

                        // /explorermap structure <structure> [decoration] [name]
                        .then(Commands.literal("structure")
                                .then(Commands.argument("structure", ResourceLocationArgument.id())
                                        .suggests(SUGGEST_STRUCTURES)
                                        .executes(ctx -> createStructureMapCmd(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "structure"),
                                                ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                null
                                        ))
                                        .then(Commands.argument("decoration", StringArgumentType.word())
                                                .suggests(SUGGEST_DECORATIONS)
                                                .executes(ctx -> createStructureMapCmd(
                                                        ctx.getSource(),
                                                        ResourceLocationArgument.getId(ctx, "structure"),
                                                        ExplorerMapManager.parseDecorationType(
                                                                StringArgumentType.getString(ctx, "decoration")
                                                        ),
                                                        null
                                                ))
                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                        .executes(ctx -> createStructureMapCmd(
                                                                ctx.getSource(),
                                                                ResourceLocationArgument.getId(ctx, "structure"),
                                                                ExplorerMapManager.parseDecorationType(
                                                                        StringArgumentType.getString(ctx, "decoration")
                                                                ),
                                                                Component.literal(StringArgumentType.getString(ctx, "name"))
                                                        ))
                                                )
                                        )
                                )
                        )

                        // /explorermap loot <loot_table> [x] [z] [decoration] [name]
                        .then(Commands.literal("loot")
                                .then(Commands.argument("loot_table", ResourceLocationArgument.id())
                                        .suggests(SUGGEST_LOOT_TABLES)
                                        .executes(ctx -> attachOrCreateLootMap(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "loot_table"),
                                                null,
                                                null,
                                                ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                null
                                        ))
                                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                                        .executes(ctx -> attachOrCreateLootMap(
                                                                ctx.getSource(),
                                                                ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                                null
                                                        ))
                                                        .then(Commands.argument("decoration", StringArgumentType.word())
                                                                .suggests(SUGGEST_DECORATIONS)
                                                                .executes(ctx -> attachOrCreateLootMap(
                                                                        ctx.getSource(),
                                                                        ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                                        IntegerArgumentType.getInteger(ctx, "z"),
                                                                        ExplorerMapManager.parseDecorationType(
                                                                                StringArgumentType.getString(ctx, "decoration")
                                                                        ),
                                                                        null
                                                                ))
                                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                                        .executes(ctx -> attachOrCreateLootMap(
                                                                                ctx.getSource(),
                                                                                ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                                ExplorerMapManager.parseDecorationType(
                                                                                        StringArgumentType.getString(ctx, "decoration")
                                                                                ),
                                                                                Component.literal(StringArgumentType.getString(ctx, "name"))
                                                                        ))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )

                        // /explorermap chestloot add|remove|list
                        .then(Commands.literal("chestloot")
                                .then(Commands.literal("add")
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .then(Commands.argument("loot_table", ResourceLocationArgument.id())
                                                        .suggests(SUGGEST_LOOT_TABLES)
                                                        .then(Commands.argument("structure", ResourceLocationArgument.id())
                                                                .suggests(SUGGEST_STRUCTURES)
                                                                .executes(ctx -> addChestLootRule(
                                                                        ctx.getSource(),
                                                                        StringArgumentType.getString(ctx, "id"),
                                                                        ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                        ResourceLocationArgument.getId(ctx, "structure"),
                                                                        (byte) Config.defaultScale,
                                                                        ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                                        1.0f,
                                                                        null
                                                                ))
                                                                .then(Commands.argument("chance", FloatArgumentType.floatArg(0.0f, 1.0f))
                                                                        .executes(ctx -> addChestLootRule(
                                                                                ctx.getSource(),
                                                                                StringArgumentType.getString(ctx, "id"),
                                                                                ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                                ResourceLocationArgument.getId(ctx, "structure"),
                                                                                (byte) Config.defaultScale,
                                                                                ExplorerMapManager.parseDecorationType(Config.defaultDecoration),
                                                                                FloatArgumentType.getFloat(ctx, "chance"),
                                                                                null
                                                                        ))
                                                                        .then(Commands.argument("decoration", StringArgumentType.word())
                                                                                .suggests(SUGGEST_DECORATIONS)
                                                                                .executes(ctx -> addChestLootRule(
                                                                                        ctx.getSource(),
                                                                                        StringArgumentType.getString(ctx, "id"),
                                                                                        ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                                        ResourceLocationArgument.getId(ctx, "structure"),
                                                                                        (byte) Config.defaultScale,
                                                                                        ExplorerMapManager.parseDecorationType(
                                                                                                StringArgumentType.getString(ctx, "decoration")
                                                                                        ),
                                                                                        FloatArgumentType.getFloat(ctx, "chance"),
                                                                                        null
                                                                                ))
                                                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                                                        .executes(ctx -> addChestLootRule(
                                                                                                ctx.getSource(),
                                                                                                StringArgumentType.getString(ctx, "id"),
                                                                                                ResourceLocationArgument.getId(ctx, "loot_table"),
                                                                                                ResourceLocationArgument.getId(ctx, "structure"),
                                                                                                (byte) Config.defaultScale,
                                                                                                ExplorerMapManager.parseDecorationType(
                                                                                                        StringArgumentType.getString(ctx, "decoration")
                                                                                                ),
                                                                                                FloatArgumentType.getFloat(ctx, "chance"),
                                                                                                StringArgumentType.getString(ctx, "name")
                                                                                        ))
                                                                                )
                                                                        )
                                                                )
                                                        )
                                                )
                                        )
                                )
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("id", StringArgumentType.word())
                                                .suggests((ctx, builder) -> {
                                                    var ids = LootChestMapManager.get(ctx.getSource().getLevel()).getAllRules()
                                                            .stream().map(LootChestMapManager.LootMapRule::id).toList();
                                                    return SharedSuggestionProvider.suggest(ids, builder);
                                                })
                                                .executes(ctx -> removeChestLootRule(
                                                        ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "id")
                                                ))
                                        )
                                )
                                .then(Commands.literal("list")
                                        .executes(ctx -> listChestLootRules(ctx.getSource()))
                                )
                        )

                        // /explorermap modify <id> <x> <z> [decoration] [name]
                        .then(Commands.literal("modify")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(SUGGEST_MARKER_IDS)
                                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                                .then(Commands.argument("z", IntegerArgumentType.integer())
                                                        .executes(ctx -> modifyMap(
                                                                ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "id"),
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                MapDecoration.Type.RED_X,
                                                                null
                                                        ))
                                                        .then(Commands.argument("decoration", StringArgumentType.word())
                                                                .suggests(SUGGEST_DECORATIONS)
                                                                .executes(ctx -> modifyMap(
                                                                        ctx.getSource(),
                                                                        StringArgumentType.getString(ctx, "id"),
                                                                        IntegerArgumentType.getInteger(ctx, "x"),
                                                                        IntegerArgumentType.getInteger(ctx, "z"),
                                                                        ExplorerMapManager.parseDecorationType(
                                                                                StringArgumentType.getString(ctx, "decoration")
                                                                        ),
                                                                        null
                                                                ))
                                                                .then(Commands.argument("name", StringArgumentType.greedyString())
                                                                        .executes(ctx -> modifyMap(
                                                                                ctx.getSource(),
                                                                                StringArgumentType.getString(ctx, "id"),
                                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                                IntegerArgumentType.getInteger(ctx, "z"),
                                                                                ExplorerMapManager.parseDecorationType(
                                                                                        StringArgumentType.getString(ctx, "decoration")
                                                                                ),
                                                                                Component.literal(StringArgumentType.getString(ctx, "name"))
                                                                        ))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )

                        // /explorermap remove <id|all>
                        .then(Commands.literal("remove")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(SUGGEST_REMOVE_IDS)
                                        .executes(ctx -> removeMarker(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")
                                        ))
                                )
                        )
        );
    }

    private static int showHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("--- ExplorerMaps Help ---").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        source.sendSuccess(() -> Component.literal("/explorermap add <x> <z> [scale] [decoration] [name]")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Creates an explorer map at coordinates.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap structure <structure> [decoration] [name]")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Creates a map to the nearest structure.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap loot <loot_table> [x] [z] [decoration] [name]")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Tags held map with a loot table, or creates a new map.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap chestloot add <id> <loot_table> <structure> [chance] [decoration] [name]")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Adds a structure explorer map to a chest loot table.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap chestloot remove <id> | list")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Manages chest loot map rules.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap modify <id> <x> <z> [decoration] [name]")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Adds or updates a marker on the map in your main hand.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap remove <id|all>")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Removes one marker or clears all markers on the held map.").withStyle(ChatFormatting.GRAY)), false);
        source.sendSuccess(() -> Component.literal("/explorermap help")
                .withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(" - Shows this help message.").withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    private static int addMap(
            CommandSourceStack source,
            int x,
            int z,
            int scale,
            String markerId,
            MapDecoration.Type decorationType,
            Component name
    ) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        ItemStack mapStack = ExplorerMapManager.createExplorerMap(
                level, x, z, (byte) scale, markerId, decorationType, name
        );

        if (!player.getInventory().add(mapStack)) {
            player.drop(mapStack, false);
        }

        source.sendSuccess(
                () -> Component.literal("Created explorer map centered at (" + x + ", " + z + ") with marker '" + markerId + "'."),
                true
        );
        return 1;
    }

    private static int createStructureMapCmd(
            CommandSourceStack source,
            ResourceLocation structureId,
            MapDecoration.Type decorationType,
            Component name
    ) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        ItemStack mapStack = ExplorerMapManager.createStructureMap(
                level,
                player.blockPosition(),
                structureId,
                (byte) Config.defaultScale,
                "target_1",
                decorationType,
                name
        );

        if (mapStack == null) {
            source.sendFailure(Component.literal("Could not find or resolve structure '" + structureId + "' within " + Config.structureSearchRadius + " chunks."));
            return 0;
        }

        if (!player.getInventory().add(mapStack)) {
            player.drop(mapStack, false);
        }

        source.sendSuccess(
                () -> Component.literal("Created explorer map to nearest " + structureId + "."),
                true
        );
        return 1;
    }

    private static int attachOrCreateLootMap(
            CommandSourceStack source,
            ResourceLocation lootTableId,
            Integer x,
            Integer z,
            MapDecoration.Type decorationType,
            Component name
    ) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }

        ItemStack held = player.getMainHandItem();
        if (x == null && z == null && ExplorerMapManager.isMapItem(held)) {
            held.getOrCreateTag().putString("ExplorerMapLootTable", lootTableId.toString());
            if (name != null) {
                held.setHoverName(name);
            }
            source.sendSuccess(
                    () -> Component.literal("Attached loot table '" + lootTableId + "' to held explorer map."),
                    true
            );
            return 1;
        }

        int targetX = x != null ? x : player.getBlockX();
        int targetZ = z != null ? z : player.getBlockZ();
        Component mapName = name != null ? name : Component.literal(lootTableId.getPath() + " Map");

        ItemStack mapStack = ExplorerMapManager.createExplorerMap(
                player.serverLevel(), targetX, targetZ, (byte) Config.defaultScale, "target_1", decorationType, mapName
        );
        mapStack.getOrCreateTag().putString("ExplorerMapLootTable", lootTableId.toString());

        if (!player.getInventory().add(mapStack)) {
            player.drop(mapStack, false);
        }

        source.sendSuccess(
                () -> Component.literal("Created explorer map with loot table '" + lootTableId + "' at (" + targetX + ", " + targetZ + ")."),
                true
        );
        return 1;
    }

    private static int addChestLootRule(
            CommandSourceStack source,
            String id,
            ResourceLocation lootTable,
            ResourceLocation structure,
            byte scale,
            MapDecoration.Type decoration,
            float chance,
            String displayName
    ) {
        LootChestMapManager manager = LootChestMapManager.get(source.getLevel());
        LootChestMapManager.LootMapRule rule = new LootChestMapManager.LootMapRule(
                id, lootTable, structure, scale, decoration, displayName, chance
        );
        manager.addRule(rule);

        source.sendSuccess(
                () -> Component.literal("Added chest loot rule '" + id + "' for " + lootTable
                        + " -> structure " + structure + " (" + (int) (chance * 100) + "%)."),
                true
        );
        return 1;
    }

    private static int removeChestLootRule(CommandSourceStack source, String id) {
        LootChestMapManager manager = LootChestMapManager.get(source.getLevel());
        if (!manager.removeRule(id)) {
            source.sendFailure(Component.literal("No chest loot rule found with ID '" + id + "'."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Removed chest loot rule '" + id + "'."), true);
        return 1;
    }

    private static int listChestLootRules(CommandSourceStack source) {
        LootChestMapManager manager = LootChestMapManager.get(source.getLevel());
        var rules = manager.getAllRules();
        if (rules.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No custom chest loot map rules registered.").withStyle(ChatFormatting.GRAY), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal("--- Chest Loot Map Rules ---").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (var rule : rules) {
            source.sendSuccess(() -> Component.literal(
                    "[" + rule.id() + "] " + rule.lootTable()
                            + " -> " + rule.structure() + " "
                            + (int) (rule.chance() * 100) + "% "
                            + rule.decoration().name().toLowerCase(Locale.ROOT)
            ).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private static int modifyMap(
            CommandSourceStack source,
            String markerId,
            int x,
            int z,
            MapDecoration.Type decorationType,
            Component name
    ) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }

        ItemStack held = player.getMainHandItem();
        if (!ExplorerMapManager.isMapItem(held)) {
            source.sendFailure(Component.literal("Hold a filled map or explorer map in your main hand."));
            return 0;
        }

        boolean updated = ExplorerMapManager.upsertTargetDecoration(
                player.serverLevel(), held, markerId, x, z, decorationType, name
        );
        if (!updated) {
            source.sendFailure(Component.literal("Failed to modify explorer map."));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal("Updated marker '" + markerId + "' to (" + x + ", " + z + ")."),
                true
        );
        return 1;
    }

    private static int removeMarker(CommandSourceStack source, String markerId) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("This command must be run by a player."));
            return 0;
        }

        ItemStack held = player.getMainHandItem();
        if (!ExplorerMapManager.isMapItem(held)) {
            source.sendFailure(Component.literal("Hold a filled map or explorer map in your main hand."));
            return 0;
        }

        ServerLevel level = player.serverLevel();
        if ("all".equalsIgnoreCase(markerId)) {
            int cleared = ExplorerMapManager.clearTargetDecorations(level, held);
            source.sendSuccess(
                    () -> Component.literal("Removed " + cleared + " marker(s) from the map."),
                    true
            );
            return cleared > 0 ? 1 : 0;
        }

        boolean removed = ExplorerMapManager.removeTargetDecoration(level, held, markerId);
        if (!removed) {
            source.sendFailure(Component.literal("No marker found with ID '" + markerId + "'."));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal("Removed marker '" + markerId + "' from the map."),
                true
        );
        return 1;
    }
}