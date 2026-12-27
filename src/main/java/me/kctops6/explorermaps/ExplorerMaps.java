package me.kctops6.explorermaps;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(ExplorerMaps.MODID)
public class ExplorerMaps {

    public static final String MODID = "explorermaps";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<LootItemFunctionType> LOOT_FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, MODID);

    public static final RegistryObject<LootItemFunctionType> DYNAMIC_MAP_FUNCTION =
            LOOT_FUNCTIONS.register(
                    "dynamic_explorer_map",
                    () -> new LootItemFunctionType(new LootTableEventHandler.DynamicExplorerMapFunction.FunctionSerializer())
            );

    public ExplorerMaps(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);

        LOOT_FUNCTIONS.register(modEventBus);
        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Initialized {} mod.", MODID);
    }

    @SubscribeEvent
    public void onRegisterCommands(final RegisterCommandsEvent event) {
        ExplorerMapCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onPlayerTick(final TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        if (serverPlayer.tickCount % 4 != 0) {
            return;
        }

        pushMapUpdate(serverPlayer, serverPlayer.getMainHandItem());
        pushMapUpdate(serverPlayer, serverPlayer.getOffhandItem());
    }

    private static void pushMapUpdate(ServerPlayer player, ItemStack stack) {
        if (!ExplorerMapManager.isMapItem(stack)) {
            return;
        }
        Integer mapId = MapItem.getMapId(stack);
        if (mapId == null) {
            return;
        }
        MapItemSavedData data = MapItem.getSavedData(stack, player.serverLevel());
        if (data == null) {
            return;
        }

        data.tickCarriedBy(player, stack);
        Packet<?> packet = data.getUpdatePacket(mapId, player);
        if (packet != null) {
            player.connection.send(packet);
        }
    }
}