package dev.factoriomon.registry;

import com.simibubi.create.AllFluids;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.FluidEntry;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.data.FmLang;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The 15 fluids of DESIGN.md section 2.3 and the apricorn caramel of section 17 (0.4.0). Every fluid is placeable and has a bucket.
 * Textures are our near-white, opaque {@code block/fluid/tinted_{still,flow}} ({@code tools/FluidTextures.java}) tinted
 * per fluid, so the colour reads as it is in JEI slots, tanks and buckets (vanilla water, used until stage 5.1, is
 * about 69 % bright and 70 % opaque and made every colour pale). Buckets use NeoForge's dynamic fluid container model.
 */
public final class FmFluids {
    private static final CreateRegistrate R = FactorioMon.REGISTRATE;
    public static final ResourceLocation STILL = FactorioMon.id("block/fluid/tinted_still");
    public static final ResourceLocation FLOW = FactorioMon.id("block/fluid/tinted_flow");
    private static final List<FluidEntry<BaseFlowingFluid.Flowing>> ALL = new ArrayList<>();

    /** Apricorn sap of the seven colours (Mixer: apricorn + water), the only member of {@code factoriomon:enamel/<colour>}. */
    public static final Map<LidColor, FluidEntry<BaseFlowingFluid.Flowing>> APRICORN_SAP = new EnumMap<>(LidColor.class);

    static {
        for (LidColor c : LidColor.values()) {
            APRICORN_SAP.put(c, fluid(c.id + "_apricorn_sap", c.rgb, 0,
                    c.en + " Apricorn Sap", c.ruMasc + " априсок", "Ведро " + c.ruMascGen + " априсока",
                    FmTags.ENAMEL.get(c)));
        }
    }

    public static final FluidEntry<BaseFlowingFluid.Flowing> BOILED_ENAMEL = fluid("boiled_enamel", 0xE8B86A, 0,
            "Boiled Enamel", "Варёная эмаль", "Ведро варёной эмали");
    public static final FluidEntry<BaseFlowingFluid.Flowing> HYDROPHOBIC_ENAMEL = fluid("hydrophobic_enamel", 0x5FC6D8, 0,
            "Hydrophobic Enamel", "Гидрофобная эмаль", "Ведро гидрофобной эмали");
    public static final FluidEntry<BaseFlowingFluid.Flowing> LUMINESCENT_ENAMEL = fluid("luminescent_enamel", 0xB6F27A, 7,
            "Luminescent Enamel", "Люминесцентная эмаль", "Ведро люминесцентной эмали");
    public static final FluidEntry<BaseFlowingFluid.Flowing> GILDED_ENAMEL = fluid("gilded_enamel", 0xF2C94C, 0,
            "Gilded Enamel", "Позолоченная эмаль", "Ведро позолоченной эмали");
    public static final FluidEntry<BaseFlowingFluid.Flowing> OBSIDIAN_ENAMEL = fluid("obsidian_enamel", 0x3B2A55, 0,
            "Obsidian Enamel", "Обсидиановая эмаль", "Ведро обсидиановой эмали");
    public static final FluidEntry<BaseFlowingFluid.Flowing> TUMBLESTONE_GLAZE = fluid("tumblestone_glaze", 0xB8A994, 0,
            "Tumblestone Glaze", "Глазурь кувыркамня", "Ведро глазури кувыркамня");
    public static final FluidEntry<BaseFlowingFluid.Flowing> SKY_GLAZE = fluid("sky_glaze", 0x8FD3F5, 0,
            "Sky Glaze", "Небесная глазурь", "Ведро небесной глазури");
    public static final FluidEntry<BaseFlowingFluid.Flowing> PATINA_SOLUTION = fluid("patina_solution", 0x5FB89A, 0,
            "Patina Solution", "Раствор патины", "Ведро раствора патины");
    /**
     * Base of every cooking recipe of mode CREATE (0.4.0, DESIGN.md 17): apricorn sap + honey + apricorn crumb in a
     * heated Mixer. Registered in both modes (registries never follow a config); in mode POT nothing makes it and JEI
     * hides it.
     */
    public static final FluidEntry<BaseFlowingFluid.Flowing> APRICORN_CARAMEL = fluid("apricorn_caramel", 0xC67A2E, 0,
            "Apricorn Caramel", "Априкорновая карамель", "Ведро априкорновой карамели");

    /**
     * 0.9.0 (PLAN_090 3.2): berries, apricorns, mint leaves and roots mashed with water. The Restoration Tank takes it through a pipe
     * (25 mB for one point of organic material); with Create: Slice & Dice a Sprinkler uses it as fertilizer.
     */
    public static final FluidEntry<BaseFlowingFluid.Flowing> ORGANIC_SLURRY = fluid("organic_slurry", 0x7A8F3A, 0,
            "Organic Slurry", "Питательная пульпа", "Ведро питательной пульпы", FmTags.ORGANIC_SLURRY);

    private FmFluids() {
    }

    public static void init() {
    }

    public static List<FluidEntry<BaseFlowingFluid.Flowing>> all() {
        return Collections.unmodifiableList(ALL);
    }

    @SafeVarargs
    private static FluidEntry<BaseFlowingFluid.Flowing> fluid(String id, int rgb, int light, String en, String ru, String ruBucket,
                                                              TagKey<Fluid>... tags) {
        FluidEntry<BaseFlowingFluid.Flowing> entry = R.fluid(id, STILL, FLOW, (p, s, f) -> new Type(p, s, f, rgb))
                .properties(p -> p.viscosity(1500).density(1200).lightLevel(light))
                .fluidProperties(p -> p.levelDecreasePerBlock(2).tickRate(15).slopeFindDistance(3).explosionResistance(100f))
                .lang(en)
                .renderType(() -> RenderType::translucent)
                .tag(tags)
                .source(BaseFlowingFluid.Source::new)
                .block()
                .lang(en)
                .build()
                .bucket()
                .lang(en + " Bucket")
                .model((ctx, prov) -> prov.getBuilder(ctx.getName())
                        .parent(new ModelFile.UncheckedModelFile(ResourceLocation.fromNamespaceAndPath("neoforge", "item/bucket")))
                        .customLoader(DynamicFluidContainerModelBuilder::begin)
                        .fluid(ctx.getEntry().content)
                        .applyTint(true)
                        .end())
                .color(() -> DynamicFluidContainerModel.Colors::new)
                .build()
                .register();
        ALL.add(entry);
        // The fluid type takes the block key or its own fluid.* key depending on registration order: name both.
        FmLang.ru("fluid." + FactorioMon.ID + "." + id, ru);
        FmLang.ru("block." + FactorioMon.ID + "." + id, ru);
        FmLang.ru("item." + FactorioMon.ID + "." + id + "_bucket", ruBucket);
        return entry;
    }

    /** One flat colour; same tint in tanks, pipes, the world and buckets. */
    private static final class Type extends AllFluids.TintedFluidType {
        private final int argb;

        Type(FluidType.Properties properties, ResourceLocation still, ResourceLocation flow, int rgb) {
            super(properties, still, flow);
            this.argb = 0xFF000000 | rgb;
        }

        @Override
        protected int getTintColor(FluidStack stack) {
            return argb;
        }

        @Override
        protected int getTintColor(FluidState state, BlockAndTintGetter getter, BlockPos pos) {
            return argb;
        }
    }
}
