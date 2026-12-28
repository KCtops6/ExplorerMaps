
package me.kctops6.explorermaps;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.config.ModConfig;

@Mod.EventBusSubscriber(modid = ExplorerMaps.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.IntValue DEFAULT_SCALE = BUILDER
            .comment("Default zoom scale for newly created explorer maps (0 = 1:1, 4 = largest).")
            .defineInRange("defaultScale", 2, 0, 4);

    private static final ForgeConfigSpec.ConfigValue<String> DEFAULT_DECORATION = BUILDER
            .comment("Default MapDecoration.Type name for new target markers (e.g., RED_X, MONUMENT, MANSION).")
            .define("defaultDecoration", "RED_X");

    private static final ForgeConfigSpec.IntValue STRUCTURE_SEARCH_RADIUS = BUILDER
            .comment("Search radius in chunks when locating structures for explorer maps.")
            .defineInRange("structureSearchRadius", 100, 1, 500);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static int defaultScale = 2;
    public static String defaultDecoration = "RED_X";
    public static int structureSearchRadius = 100;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {

        if (!event.getConfig().getModId().equals(ExplorerMaps.MODID)
                || event.getConfig().getType() != ModConfig.Type.COMMON) {
            return;
        }

        defaultScale = DEFAULT_SCALE.get();
        structureSearchRadius = STRUCTURE_SEARCH_RADIUS.get();

        String configuredDecoration = DEFAULT_DECORATION.get();

        if (ExplorerMapManager.isValidDecorationType(configuredDecoration)) {
            defaultDecoration = configuredDecoration.trim().toUpperCase(java.util.Locale.ROOT);
        } else {
            defaultDecoration = "RED_X";

            ExplorerMaps.LOGGER.warn(
                    "Invalid defaultDecoration '{}' in ExplorerMaps configuration. Falling back to RED_X.",
                    configuredDecoration
            );
        }
    }
}
