
package me.kctops6.explorermaps;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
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
            DeferredRegister.create(
                    Registries.LOOT_FUNCTION_TYPE,
                    MODID
            );

    public static final RegistryObject<LootItemFunctionType> DYNAMIC_MAP_FUNCTION =
            LOOT_FUNCTIONS.register(
                    "dynamic_explorer_map",
                    () -> new LootItemFunctionType(
                            new LootTableEventHandler.DynamicExplorerMapFunction.FunctionSerializer()
                    )
            );

    public ExplorerMaps(FMLJavaModLoadingContext context) {

        IEventBus modEventBus = context.getModEventBus();

        modEventBus.addListener(this::commonSetup);

        LOOT_FUNCTIONS.register(modEventBus);

        context.registerConfig(
                ModConfig.Type.COMMON,
                Config.SPEC
        );

        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {

        LOGGER.info("Initialized {} mod.", MODID);
    }

    @SubscribeEvent
    public void onRegisterCommands(final RegisterCommandsEvent event) {

        ExplorerMapCommand.register(event.getDispatcher());
    }
}
