package dev.factoriomon;

import com.simibubi.create.foundation.data.CreateRegistrate;
import dev.factoriomon.automation.FmAutomation;
import dev.factoriomon.client.FmClient;
import dev.factoriomon.compat.RecipeRemovals;
import dev.factoriomon.config.FmConfig;
import dev.factoriomon.cooking.CobblemonPots;
import dev.factoriomon.data.FmDataGen;
import dev.factoriomon.helditems.HeldItemRecipes;
import dev.factoriomon.machines.MachineRecipes;
import dev.factoriomon.registry.FmAttachments;
import dev.factoriomon.registry.FmBlocks;
import dev.factoriomon.registry.FmComponents;
import dev.factoriomon.registry.FmConditions;
import dev.factoriomon.registry.FmIngredients;
import dev.factoriomon.registry.FmCreativeTab;
import dev.factoriomon.registry.FmDisplaySources;
import dev.factoriomon.registry.FmFluids;
import dev.factoriomon.registry.FmItems;
import dev.factoriomon.registry.FmRecipes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(FactorioMon.ID)
public final class FactorioMon {
    public static final String ID = "factoriomon";

    /** Items are not put into a tab by Registrate: {@link FmCreativeTab} lists them in its own order. */
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null);

    public FactorioMon(IEventBus modBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modBus);

        FmComponents.register(modBus);
        FmAttachments.register(modBus);
        FmItems.init();
        FmFluids.init();
        FmBlocks.register(modBus);
        FmAutomation.register(modBus);
        dev.factoriomon.radar.RadarServer.register(modBus);
        FmDisplaySources.register(modBus);
        FmRecipes.register(modBus);
        FmCreativeTab.register(modBus);
        FmConditions.register(modBus);
        FmIngredients.register(modBus);
        // 1.0.0: the vat's seasoning names are Cobblemon's processors; an unknown name fails the parse of the recipe
        dev.factoriomon.content.vat.VatSeasoning.setProcessorCheck(dev.factoriomon.compat.cobblemon.CobblemonSeasoning::isKnown);
        CobblemonPots.register();
        HeldItemRecipes.register();
        RecipeRemovals.register();
        MachineRecipes.register();
        FmDataGen.init();

        container.registerConfig(ModConfig.Type.COMMON, FmConfig.COMMON_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, FmConfig.CLIENT_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, FmConfig.SERVER_SPEC);

        modBus.addListener(FmDataGen::gather);
        if (FMLEnvironment.dist.isClient()) {
            FmClient.init(container, modBus);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
