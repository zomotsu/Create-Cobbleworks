package dev.factoriomon.data;

import com.tterrag.registrate.providers.ProviderType;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.Coat;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.data.recipe.FmRecipeProvider;
import dev.factoriomon.helditems.HeldItemIds;
import dev.factoriomon.helditems.FormItemIds;
import dev.factoriomon.helditems.MegaItemIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import dev.factoriomon.registry.FmTags;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Data run ({@code ./gradlew runData}). Registrate writes item and fluid models, en_us.json and the tags
 * set on builders; this class adds ru_ru.json, tags with optional entries from other mods and texts that
 * are not registry names.
 */
public final class FmDataGen {
    private FmDataGen() {
    }

    /** Texts and tags; called from the mod constructor so that both data and game runs know them. */
    public static void init() {
        for (Coat coat : Coat.values()) {
            FmLang.both(coat.translationKey(), coat.en, coat.ru);
        }
        FmLang.both(WetBallLidItem.TOOLTIP_COAT, "Coat: %s", "Покрытие: %s");
        FmLang.both(WetBallLidItem.TOOLTIP_BASE, "On: %s", "Основа: %s");
        FmLang.both(WetBallLidItem.TOOLTIP_EMPTY, "Not coated", "Без покрытия");
        FmTexts.register();

        FactorioMon.REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS, prov -> {
            prov.addTag(FmTags.SULFUR)
                    .addOptionalTag(FmTags.C_SULFUR_DUSTS.location())
                    .addOptional(rl("burnt_additions", "sulphur"));
            prov.addTag(FmTags.HYDROPHOBIC_AGENTS).addTag(FmTags.SULFUR)
                    .add(Items.HONEYCOMB, Items.WEATHERED_COPPER);
            // 0.5.0 (DESIGN.md 18): Cobblemon is required, Mega Showdown optional
            var held = prov.addTag(FmTags.HELD_ITEMS);
            for (String id : HeldItemIds.HELD_ITEMS) {
                if (HeldItemIds.optional(id)) {
                    held.addOptional(ResourceLocation.parse(id));
                } else {
                    held.add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse(id)));
                }
            }
            var mega = prov.addTag(FmTags.MEGA_ITEMS);
            MegaItemIds.TAGGED.forEach(id -> mega.addOptional(ResourceLocation.parse(id)));
            var forms = prov.addTag(FmTags.FORM_ITEMS);
            FormItemIds.FROM_TABLE.forEach(id -> forms.addOptional(ResourceLocation.parse(id)));
            var formLine = prov.addTag(FmTags.FORM_LINE);
            FormItemIds.LINE.forEach(id -> formLine.addOptional(ResourceLocation.parse(id)));
            var machines = prov.addTag(FmTags.MACHINES);
            dev.factoriomon.data.recipe.FmRecipeMatrix.MACHINES.forEach(id -> machines.add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse("cobblemon:" + id))));
            // 0.9.0 (PLAN_090 3.2): the Mixer's slurry takes the berries, apricorns, mint leaves, big root and medicinal leek of Cobblemon
            prov.addTag(FmTags.SLURRY_ORGANICS)
                    .addOptionalTag(ResourceLocation.parse("cobblemon:berries"))
                    .addOptionalTag(ResourceLocation.parse("cobblemon:apricorns"))
                    .addOptionalTag(ResourceLocation.parse("cobblemon:mint_leaves"))
                    .add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse("cobblemon:big_root")))
                    .add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse("cobblemon:medicinal_leek")));
            // 0.9.0 (PLAN_090 4.2): Dragons Plus' Bulk Coloring leaves the lids, the elite and ancient balls and the apricorns alone;
            // every entry is optional. The liquid saps are not in #c:dyes/*, so its dye mixing never sees them.
            var noColoring = prov.addTag(FmTags.DP_NOT_APPLICABLE_FOR_COLORING);
            noColoring.addOptionalTag(FmTags.ELITE_BALLS.location()).addOptionalTag(FmTags.ANCIENT_BALLS.location());
            noColoring.addOptionalTag(FmTags.COBBLEMON_APRICORNS.location());
            dev.factoriomon.registry.FmItems.noColoringLids().forEach(id -> noColoring.addOptional(id));
            for (LidColor color : LidColor.values()) {
                noColoring.addOptional(FactorioMon.id(color.id + "_apricorn_sap_bucket"));
            }
            // Final balance: both herbs of the Max Revive are Cobblemon items (required)
            prov.addTag(FmTags.MAX_REVIVE_HERBS)
                    .add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse("cobblemon:vivichoke")))
                    .add(ResourceKey.create(Registries.ITEM, ResourceLocation.parse("cobblemon:heal_powder")));
            // 0.9.0 (phase 5): soft compatibilities, every entry optional
            var silver = prov.addTag(FmTags.SILVER_CAPS);
            dev.factoriomon.data.recipe.FmRecipeMatrix.SILVER_CAPS.forEach(c ->
                    silver.addOptional(rl(dev.factoriomon.data.recipe.FmRecipeMatrix.BOTTLE_CAPS, c[1])));
            var shards = prov.addTag(FmTags.TERA_SHARDS);
            dev.factoriomon.data.recipe.FmRecipeMatrix.TERA_TYPES.forEach(t -> shards.addOptional(rl("mega_showdown", t + "_tera_shard")));
            var exchange = prov.addTag(FmTags.HELD_ITEM_EXCHANGE_INPUTS);
            HeldItemIds.EXCHANGE_INPUTS.forEach(id -> exchange.addOptional(ResourceLocation.parse(id)));
        });
        FactorioMon.REGISTRATE.addDataGenerator(ProviderType.FLUID_TAGS, prov -> {
            // 0.9.0: Slice & Dice's Sprinkler fertilizes with the slurry; without that mod the tag is never read
            prov.addTag(FmTags.SLICE_AND_DICE_FERTILIZER).addOptional(FactorioMon.id("organic_slurry"));
            var saps = prov.addTag(FmTags.APRICORN_SAPS);
            for (LidColor color : LidColor.values()) {
                saps.addTag(FmTags.ENAMEL.get(color));
            }
        });
    }

    public static void gather(GatherDataEvent event) {
        PackOutput output = event.getGenerator().getPackOutput();
        event.getGenerator().addProvider(event.includeClient(), new LanguageProvider(output, FactorioMon.ID, "ru_ru") {
            @Override
            protected void addTranslations() {
                FmLang.russian().forEach(this::add);
            }
        });
        event.getGenerator().addProvider(event.includeServer(), new FmRecipeProvider(output));
    }

    private static ResourceLocation rl(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
}
