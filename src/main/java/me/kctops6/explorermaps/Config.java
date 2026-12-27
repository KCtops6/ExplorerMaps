package me.kctops6.explorermaps;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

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
        defaultScale = DEFAULT_SCALE.get();
        defaultDecoration = DEFAULT_DECORATION.get();
        structureSearchRadius = STRUCTURE_SEARCH_RADIUS.get();
    }
}