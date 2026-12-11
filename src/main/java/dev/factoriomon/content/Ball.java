package dev.factoriomon.content;

import java.util.Locale;

/**
 * The 48 Cobblemon balls FactorioMon produces: 32 modern and 16 ancient (DESIGN.md, section 7).
 * Names are copied from the en_us and ru_ru files of Cobblemon 1.8.4.
 */
public enum Ball {
    POKE("poke_ball", false, false, "Poké Ball", "Покебол"),
    PREMIER("premier_ball", false, false, "Premier Ball", "Премьербол"),
    CITRINE("citrine_ball", false, false, "Citrine Ball", "Цитринбол"),
    VERDANT("verdant_ball", false, false, "Verdant Ball", "Вердантбол"),
    AZURE("azure_ball", false, false, "Azure Ball", "Азурбол"),
    ROSEATE("roseate_ball", false, false, "Roseate Ball", "Розеатбол"),
    SLATE("slate_ball", false, false, "Slate Ball", "Слейтбол"),
    HEAL("heal_ball", false, false, "Heal Ball", "Хилбол"),
    CHERISH("cherish_ball", false, false, "Cherish Ball", "Черишбол"),
    SAFARI("safari_ball", false, false, "Safari Ball", "Сафарибол"),
    GREAT("great_ball", false, false, "Great Ball", "Грейтбол"),
    FAST("fast_ball", false, false, "Fast Ball", "Фастбол"),
    SPORT("sport_ball", false, false, "Sport Ball", "Спортбол"),
    PARK("park_ball", false, false, "Park Ball", "Паркбол"),
    LEVEL("level_ball", false, false, "Level Ball", "Левелбол"),
    FRIEND("friend_ball", false, false, "Friend Ball", "Френдбол"),
    NEST("nest_ball", false, false, "Nest Ball", "Нестбол"),
    ULTRA("ultra_ball", false, false, "Ultra Ball", "Ультрабол"),
    QUICK("quick_ball", false, false, "Quick Ball", "Квикбол"),
    TIMER("timer_ball", false, false, "Timer Ball", "Таймербол"),
    REPEAT("repeat_ball", false, false, "Repeat Ball", "Репитбол"),
    LOVE("love_ball", false, false, "Love Ball", "Лавбол"),
    DIVE("dive_ball", false, false, "Dive Ball", "Дайвбол"),
    NET("net_ball", false, false, "Net Ball", "Нетбол"),
    LURE("lure_ball", false, false, "Lure Ball", "Люрбол"),
    MOON("moon_ball", false, false, "Moon Ball", "Мунбол"),
    DUSK("dusk_ball", false, false, "Dusk Ball", "Даскбол"),
    HEAVY("heavy_ball", false, false, "Heavy Ball", "Хэвибол"),
    LUXURY("luxury_ball", false, false, "Luxury Ball", "Лакшерибол"),
    MASTER("master_ball", false, true, "Master Ball", "Мастербол"),
    BEAST("beast_ball", false, true, "Beast Ball", "Бистбол"),
    DREAM("dream_ball", false, true, "Dream Ball", "Дримбол"),
    ANCIENT_POKE("ancient_poke_ball", true, false, "Ancient Poké Ball", "Древний покебол"),
    ANCIENT_AZURE("ancient_azure_ball", true, false, "Ancient Azure Ball", "Древний азурбол"),
    ANCIENT_CITRINE("ancient_citrine_ball", true, false, "Ancient Citrine Ball", "Древний цитринбол"),
    ANCIENT_ROSEATE("ancient_roseate_ball", true, false, "Ancient Roseate Ball", "Древний розеатбол"),
    ANCIENT_SLATE("ancient_slate_ball", true, false, "Ancient Slate Ball", "Древний слейтбол"),
    ANCIENT_VERDANT("ancient_verdant_ball", true, false, "Ancient Verdant Ball", "Древний вердантбол"),
    ANCIENT_IVORY("ancient_ivory_ball", true, false, "Ancient Ivory Ball", "Древний айворибол"),
    ANCIENT_GREAT("ancient_great_ball", true, false, "Ancient Great Ball", "Древний грейтбол"),
    ANCIENT_ULTRA("ancient_ultra_ball", true, false, "Ancient Ultra Ball", "Древний ультрабол"),
    ANCIENT_HEAVY("ancient_heavy_ball", true, false, "Ancient Heavy Ball", "Древний хэвибол"),
    ANCIENT_LEADEN("ancient_leaden_ball", true, false, "Ancient Leaden Ball", "Древний лиденбол"),
    ANCIENT_GIGATON("ancient_gigaton_ball", true, false, "Ancient Gigaton Ball", "Древний гигатонбол"),
    ANCIENT_FEATHER("ancient_feather_ball", true, false, "Ancient Feather Ball", "Древний фезербол"),
    ANCIENT_WING("ancient_wing_ball", true, false, "Ancient Wing Ball", "Древний вингбол"),
    ANCIENT_JET("ancient_jet_ball", true, false, "Ancient Jet Ball", "Древний джетбол"),
    ANCIENT_ORIGIN("ancient_origin_ball", true, true, "Ancient Origin Ball", "Древний ориджинбол");

    /** Path of the finished ball in the {@code cobblemon} namespace. */
    public final String cobblemonId;
    public final boolean ancient;
    /** Elite balls never produce scrap in the Calibrator. */
    public final boolean elite;
    public final String nameEn;
    public final String nameRu;

    Ball(String cobblemonId, boolean ancient, boolean elite, String nameEn, String nameRu) {
        this.cobblemonId = cobblemonId;
        this.ancient = ancient;
        this.elite = elite;
        this.nameEn = nameEn;
        this.nameRu = nameRu;
    }

    /** Id of the uncalibrated ball: {@code unfinished_<ball>}. */
    public String unfinishedId() {
        return "unfinished_" + cobblemonId;
    }

    public String uncalibratedNameEn() {
        return "Uncalibrated " + nameEn;
    }

    public String uncalibratedNameRu() {
        return "Неоткалиброванный " + nameRu.substring(0, 1).toLowerCase(Locale.ROOT) + nameRu.substring(1);
    }
}
