package dev.factoriomon.client;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.client.ponder.FmPonderPlugin;
import dev.factoriomon.cooking.CobblemonPots;
import dev.factoriomon.data.FmTexts;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Client-only setup. Item tints are registered by Registrate ({@code ItemBuilder.color}); the Calibrator's
 * renderer and Flywheel visual by its block entity builder ({@code FmBlocks}).
 */
public final class FmClient {
    private FmClient() {
    }

    public static void radarBlockChanged(net.minecraft.core.BlockPos pos) {
        var terrain = terrain();
        if (terrain != null) terrain.changed(pos);
    }

    /** The land of the open map, or of the one closed a moment ago. */
    private static RadarTerrain terrain() {
        return Minecraft.getInstance().screen instanceof RadarScreen screen ? screen.terrain : RadarTerrain.resting();
    }

    private static void radarChunk(ChunkEvent event) {
        var terrain = terrain();
        if (terrain != null && event.getLevel() == Minecraft.getInstance().level) {
            terrain.chunkChanged(event.getChunk().getPos(), event instanceof ChunkEvent.Unload);
        }
    }

    public static void init(ModContainer container, IEventBus modBus) {
        // Mods → FactorioMon → Config: both files, with the translated names from en_us/ru_ru.
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (mod, parent) -> new SettingsHub(new ConfigurationScreen(mod, parent), parent, FactorioMon.ID, FmConfigScreen.PAGES, FmConfigScreen::new, WorkPanel::new));
        // Partial models must exist before the models are loaded.
        FmPartials.init();
        dev.factoriomon.radar.RadarServer.client = RadarScreen::receive;
        dev.factoriomon.radar.RadarServer.models = RadarScreen::models;
        dev.factoriomon.radar.RadarServer.beam = RadarBeam::receive;
        dev.factoriomon.radar.RadarServer.spawns = RadarScreen::spawns;
        NeoForge.EVENT_BUS.addListener(RadarBeam::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class,
                event -> {
                    RadarBeam.tick();
                    RadarTerrain.tickResting();
                });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.level.LevelEvent.Unload.class, event -> {
            if (event.getLevel() == Minecraft.getInstance().level) {
                RadarBeam.clear();
                RadarTerrain.drop();
            }
        });
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Load.class, FmClient::radarChunk);
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, FmClient::radarChunk);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class,
                event -> RadarBeam.clear());
        modBus.addListener(FMLClientSetupEvent.class, event -> PonderIndex.addPlugin(new FmPonderPlugin()));
        NeoForge.EVENT_BUS.addListener(FmClient::potTooltip);
        NeoForge.EVENT_BUS.addListener(FmClient::ballTooltip);
        NeoForge.EVENT_BUS.addListener(StepHints::tooltip);
    }

    /**
     * 1.0.3: a Poké Ball of Cobblemon says where it comes from when {@code recipes.disableCobblemonBallCrafting} removed the
     * crafting table recipes. Read from the recipes the server sent (no Cobblemon recipe for the Poké Ball), so it needs no
     * config sync and is right on servers too.
     */
    private static void ballTooltip(ItemTooltipEvent event) {
        var level = Minecraft.getInstance().level;
        if (level == null || event.getItemStack().isEmpty()) {
            return;
        }
        var id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        if (!"cobblemon".equals(id.getNamespace()) || !id.getPath().endsWith("_ball")) {
            return;
        }
        var recipes = level.getRecipeManager();
        var pokeBall = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobblemon", "poke_ball");
        if (recipes.byKey(pokeBall).isEmpty() && recipes.byKey(id).isEmpty()) {
            boolean starter = id.equals(pokeBall) && recipes.byKey(FactorioMon.id("crafting/starter_poke_ball")).isPresent();
            event.getToolTip().add(Component.translatable(starter ? FmTexts.TOOLTIP_STARTER_BALL : FmTexts.TOOLTIP_BALL_LINES)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * 0.4.0 (DESIGN.md 17): a campfire pot already in an inventory says why it cooks nothing, when the server runs
     * cooking mode CREATE (read from the recipes it sent: no pot recipes, our caramel recipe present).
     */
    private static void potTooltip(ItemTooltipEvent event) {
        var level = Minecraft.getInstance().level;
        if (level == null || event.getItemStack().isEmpty()
                || !CobblemonPots.POT_ITEMS.contains(BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).toString())) {
            return;
        }
        var recipes = level.getRecipeManager();
        if (!CobblemonPots.potRecipesLoaded(recipes) && CobblemonPots.createCookingLoaded(recipes)) {
            event.getToolTip().add(Component.translatable(FmTexts.TOOLTIP_POT_OFF).withStyle(ChatFormatting.GRAY));
        }
    }
}
