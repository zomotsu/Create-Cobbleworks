package dev.factoriomon.registry;

import com.tterrag.registrate.util.entry.ItemEntry;
import dev.factoriomon.FactorioMon;
import dev.factoriomon.content.Ball;
import dev.factoriomon.content.Coat;
import dev.factoriomon.content.Coating;
import dev.factoriomon.content.LidColor;
import dev.factoriomon.content.WetBallLidItem;
import dev.factoriomon.data.FmLang;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

public final class FmCreativeTab {
    public static final String TITLE_KEY = "itemGroup." + FactorioMon.ID + ".main";
    private static final DeferredRegister<CreativeModeTab> REGISTER = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FactorioMon.ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable(TITLE_KEY))
            .icon(() -> FmItems.UNCALIBRATED.get(Ball.POKE).asStack())
            .displayItems((params, output) -> {
                output.accept(FmBlocks.BALL_CALIBRATOR.get());
                output.accept(FmBlocks.STAMP_PRESS.get());
                output.accept(FmBlocks.APOTHECARY_VAT.get());
                output.accept(FmBlocks.POKE_DYNAMO.get());
                output.accept(FmBlocks.POKE_TREADMILL.get());
                output.accept(FmBlocks.POKE_HEARTH.get());
                output.accept(FmBlocks.POKE_SPRING.get());
                output.accept(FmBlocks.POKE_FREEZER.get());
                output.accept(FmBlocks.POKE_GENERATOR.get());
                for (ItemEntry<? extends Item> entry : FmItems.inTabOrder()) {
                    if (entry == FmItems.WET_BALL_LID) {
                        // Only coated variants: a wet lid without the component has no use.
                        for (Coating coating : knownWetLids()) {
                            output.accept(WetBallLidItem.withCoating(FmItems.WET_BALL_LID.get(), coating, 1));
                        }
                    } else if (entry != FmItems.CHARGED_RAIDITE || net.neoforged.fml.ModList.get().isLoaded("cobblemonraiddens")) {
                        output.accept(entry.get());
                    }
                }
                FmFluids.all().forEach(fluid -> fluid.getBucket().ifPresent(output::accept));
            })
            .build());

    static {
        FmLang.both(TITLE_KEY, "Create: Cobbleworks", "Create: Cobbleworks");
    }

    private FmCreativeTab() {
    }

    public static void register(IEventBus modBus) {
        REGISTER.register(modBus);
    }

    /**
     * Wet lids the production chains of DESIGN.md section 4.1 make: a blank lid (modern) and a wooden lid (ancient,
     * 0.3.0) with each of the seven saps, and the coloured lids under the special enamels (Dive, Net, Lure; Dusk, Moon,
     * Dream).
     */
    public static List<Coating> knownWetLids() {
        List<Coating> list = new ArrayList<>();
        for (LidColor color : LidColor.values()) {
            list.add(Coating.of(FmItems.BLANK_BALL_LID.get(), Coat.of(color)));
        }
        for (LidColor color : LidColor.values()) {
            list.add(Coating.of(FmItems.APRICORN_BALL_LID.get(), Coat.of(color)));
        }
        list.add(Coating.of(FmItems.LIDS.get(LidColor.BLUE).get(), Coat.HYDROPHOBIC));
        list.add(Coating.of(FmItems.LIDS.get(LidColor.BLACK).get(), Coat.HYDROPHOBIC));
        list.add(Coating.of(FmItems.LIDS.get(LidColor.RED).get(), Coat.HYDROPHOBIC));
        list.add(Coating.of(FmItems.LIDS.get(LidColor.GREEN).get(), Coat.LUMINESCENT));
        list.add(Coating.of(FmItems.LIDS.get(LidColor.BLUE).get(), Coat.LUMINESCENT));
        list.add(Coating.of(FmItems.LIDS.get(LidColor.PINK).get(), Coat.LUMINESCENT));
        return list;
    }
}
