
package me.kctops6.explorermaps;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.Serializer;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(
        modid = ExplorerMaps.MODID,
        bus = Mod.EventBusSubscriber.Bus.FORGE
)
public class LootTableEventHandler {

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {

        ResourceLocation tableId = event.getName();

        if (!tableId.getPath().startsWith("chests/")) {
            return;
        }

        LootPool pool = LootPool.lootPool()
                .name("explorermaps_dynamic_" + tableId.getPath().replace('/', '_'))
                .add(
                        LootItem.lootTableItem(Items.AIR)
                                .apply(() -> new DynamicExplorerMapFunction(tableId))
                )
                .build();

        event.getTable().addPool(pool);
    }

    public static class DynamicExplorerMapFunction implements LootItemFunction {

        private final ResourceLocation tableId;

        public DynamicExplorerMapFunction(ResourceLocation tableId) {
            this.tableId = tableId;
        }

        @Override
        public LootItemFunctionType getType() {
            return ExplorerMaps.DYNAMIC_MAP_FUNCTION.get();
        }

        @Override
        public ItemStack apply(
                ItemStack stack,
                LootContext context
        ) {

            ServerLevel level = context.getLevel();

            LootChestMapManager manager = LootChestMapManager.get(level);

            List<LootChestMapManager.LootMapRule> rules =
                    manager.getRulesForTable(tableId);

            if (rules.isEmpty()) {
                return ItemStack.EMPTY;
            }

            Vec3 originVec = context.hasParam(LootContextParams.ORIGIN)
                    ? context.getParamOrNull(LootContextParams.ORIGIN)
                    : null;

            BlockPos origin = originVec != null
                    ? BlockPos.containing(originVec)
                    : level.getSharedSpawnPos();

            for (LootChestMapManager.LootMapRule rule : rules) {

                // A chance of 0 must never succeed.
                // A chance of 1 must always succeed.

                if (context.getRandom().nextFloat() < rule.chance()) {

                    ItemStack generated =
                            LootChestMapManager.createMapFromRule(
                                    level,
                                    origin,
                                    rule
                            );

                    if (generated != null) {
                        return generated;
                    }
                }
            }

            return ItemStack.EMPTY;
        }

        public static class FunctionSerializer
                implements Serializer<DynamicExplorerMapFunction> {

            @Override
            public void serialize(
                    JsonObject json,
                    DynamicExplorerMapFunction fn,
                    JsonSerializationContext ctx
            ) {

                json.addProperty(
                        "table",
                        fn.tableId.toString()
                );
            }

            @Override
            public DynamicExplorerMapFunction deserialize(
                    JsonObject json,
                    JsonDeserializationContext ctx
            ) {

                return new DynamicExplorerMapFunction(
                        new ResourceLocation(
                                json.get("table").getAsString()
                        )
                );
            }
        }
    }
}
