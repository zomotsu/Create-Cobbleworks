package dev.factoriomon.config;

import dev.factoriomon.FactorioMon;
import dev.factoriomon.data.FmLang;

/** The short line under each option on the settings screen; the tooltip has the whole story. */
final class FmConfigHints {
    private static final String KEY = FactorioMon.ID + ".configuration.";

    private FmConfigHints() {
    }

    static void register() {
        value("radarMapRange", "quarter", "A quarter of the render distance", "Четверть вашей прогрузки");
        value("radarMapRange", "half", "Half of the render distance", "Половина вашей прогрузки");
        value("radarMapRange", "most", "Most of the render distance", "Три четверти вашей прогрузки");
        value("radarMapRange", "full", "The whole render distance", "Вся ваша прогрузка");
        flag("radar.enabled", "Radar available", "Radar disabled", "Радар доступен", "Радар отключён");
        FmLang.both(KEY + "open", "Open", "Открыть");
        FmLang.both(KEY + "page.0", "What can be made and automated", "Что можно сделать и автоматизировать");
        FmLang.both(KEY + "page.1", "How far the map of the radar reaches", "Как далеко видно на карте радара");
        FmLang.both(KEY + "page.2", "Speeds, energy and Pokémon at work", "Скорость, энергия и покемоны-рабочие");
        FmLang.both(KEY + "page.closed", "Open a world of your own to change it", "Можно менять в своём открытом мире");
        FmLang.both(KEY + "blocked", "Needs %s", "Нужен мод %s");
        FmLang.both(KEY + "search", "Search", "Поиск");
        FmLang.both(KEY + "panel", "Point at a row to read about it here. The arrow beside a button brings the default back.", "Наведите на строку, и здесь появится рассказ о ней. Стрелка у кнопки вернёт значение по умолчанию.");
        FmLang.both(KEY + "changed", "Changed here: %s", "Изменено: %s");
        FmLang.both(KEY + "nothing", "Nothing found", "Ничего не найдено");

        flag("recipes.disableCobblemonBallCrafting", "The crafting table makes no Poké Balls", "The crafting table works too",
                "На верстаке покебол не сделать", "Верстак тоже работает");
        flag("recipes.starterPokeBall", "The first ball needs no machines", "Even the first ball needs machines",
                "Первый шар можно сделать без машин", "Даже первый шар только на машинах");
        flag("recipes.cutRawApricorns", "The Saw cuts any apricorn", "The Saw cuts only washed ones",
                "Пила режет любые априкорны", "Пила режет только мытые");
        value("recipes.cookingMode", "pot", "Cooked as in Cobblemon", "Готовятся, как в Cobblemon");
        value("recipes.cookingMode", "create", "Made by machines, the pot is off", "Делают машины, котелок отключён");
        value("recipes.heldItemMode", "vanilla", "Crafted as in Cobblemon", "Делаются, как в Cobblemon");
        value("recipes.heldItemMode", "create", "Only on Create's machines", "Только на машинах Create");
        flag("recipes.createMachines", "The PC and others are pressed in a Basin", "The PC and others are crafted as usual",
                "ПК и другие прессуются в чаше", "ПК и другие делаются на верстаке");
        flag("recipes.evolutionStones", "Machines get and convert stones", "Stones come only from ores",
                "Машины добывают и меняют камни", "Камни только из руд");
        flag("recipes.useNewAge", "Some recipes need the Energiser", "They are made without energy",
                "Части рецептов нужен Электризатор", "Они делаются без энергии");
        flag("recipes.useDragonsPlusFreezing", "Three lids can be frozen under a fan", "Those lids are only washed",
                "Три крышки можно заморозить", "Эти крышки только промываются");
        flag("recipes.useDragonsPlusEnding", "Used for lids and the Dragon Scale", "Lids are made another way",
                "Нужно для крышек и драконьей чешуи", "Крышки делаются иначе");
        flag("recipes.useDragonsPlusColoring", "The Red Card can be dyed under a fan", "Only a Deployer dyes it",
                "Красную карточку можно покрасить", "Красит только активатор");
        flag("recipes.sliceAndDiceCutting", "The Slicer cuts lids like the Saw", "Only the Saw cuts lids",
                "Резчик режет крышки, как пила", "Крышки режет только пила");
        flag("recipes.replaceAbilityPatchRecipe", "Made only with the Apothecary Vat", "The crafting table works too",
                "На верстаке пластырь не сделать", "Верстак тоже работает");
        flag("recipes.teraShardRecycling", "A gem changes the type of shards", "A Basin does not change shards",
                "Самоцвет меняет тип осколков", "Чаша осколки не меняет");
        flag("recipes.formLine", "Plates, orbs and masks from machines", "Only other mods give them",
                "Плиты, сферы и маски на машинах", "Их дают только другие моды");
        flag("recipes.bottleCapsGolden", "From six silver caps on a line", "Made at the crafting table",
                "Из шести серебряных на линии", "Делается на верстаке");
        flag("recipes.bottleCapsSilver", "Made on expensive lines", "Made at the crafting table",
                "Делаются на дорогих линиях", "Делаются на верстаке");
        flag("recipes.bottleCapsRemint", "Three silver caps make one you choose", "Silver caps are not exchanged",
                "Три крышки меняются на нужную", "Крышки не обмениваются");
        flag("recipes.raidDensLine", "Machines make them from raidite", "As in Raid Dens",
                "Машины делают их из рейдита", "Как в Raid Dens");

        flag("automation.harvestApricorns", "Harvesters pick ripe apricorns", "Harvesters do not pick them",
                "Комбайн собирает спелые априкорны", "Комбайн их не собирает");
        flag("automation.keepApricornLeaves", "Harvesters leave the leaves alone", "Harvesters cut the leaves too",
                "Комбайн не срезает листья", "Комбайн срезает и листья");
        flag("automation.harvestBerries", "Harvesters pick ripe berries", "Harvesters do not pick them",
                "Комбайн собирает спелые ягоды", "Комбайн их не собирает");
        flag("automation.harvestHeartyGrains", "Harvesters reap the ripe top half", "Harvesters do not reap them",
                "Комбайн жнёт спелую верхушку", "Комбайн их не жнёт");
        flag("automation.harvestRevivalHerbs", "Harvesters cut only ripe herbs", "Cut as Create does it",
                "Комбайн срезает только спелую", "Режется, как заведено в Create");
        flag("automation.harvestTumblestone", "Picks clusters and plants one back", "Harvesters stop in front of it",
                "Собирает друзы, сажает обратно", "Комбайн упирается в друзу");
        flag("automation.gildedChests", "Work with funnels and arms", "Machines do not reach them",
                "Работают со шлюзами и руками", "Машины с ними не работают");
        flag("automation.campfirePots", "Machines put food in and take it out", "Machines do not reach them",
                "Машины кладут еду и забирают", "Машины с ними не работают");
        flag("automation.fossilMachines", "Machines put fossils in", "Machines do not reach them",
                "Машины кладут окаменелости", "Машины с ними не работают");
        flag("automation.displayCases", "Machines put an item in and take it", "Machines do not reach them",
                "Машины кладут предмет и забирают", "Машины с ними не работают");
        flag("automation.tmMachines", "Machines put blanks in and take TMs", "Machines do not reach them",
                "Машины кладут и забирают ТМ", "Машины с ними не работают");
        flag("automation.restorationTankSlurry", "Pipes fill the tank with slurry", "Only items go in",
                "Трубы заливают пульпу", "Только предметы, без труб");
        flag("automation.healingMachinePower", "Charges from energy in seconds", "Charges slowly, as in Cobblemon",
                "Заряжается энергией за секунды", "Заряжается медленно, как обычно");
        flag("automation.restorationTankPower", "Works faster with energy", "Works at the usual speed",
                "С энергией работает быстрее", "Работает с обычной скоростью");
        flag("automation.healingMachineRequiresWrench", "Dropped only by a Create Wrench", "Taken as in Cobblemon",
                "Забирается только ключом Create", "Забирается, как в Cobblemon");
        flag("automation.cobblemonDisplaySources", "Boards show Cobblemon's machines", "Nothing about Cobblemon on boards",
                "Табло показывают машины Cobblemon", "На табло нет данных Cobblemon");
        flag("hints.nextStep", "A part tells what to do with it", "Parts have no hint",
                "Деталь подскажет, что делать", "У деталей нет подсказки");
        hint("recipes", "Which recipes exist", "Какие рецепты есть в игре");
        hint("automation", "How machines meet Cobblemon's blocks", "Как машины работают с Cobblemon");
        hint("hints", "Help for new players", "Помощь новичкам");

        hint("calibrator", "Speed for each ball, and stress", "Скорость для шаров и нагрузка");
        hint("calibrator.stressLight", "SU per RPM: idle, copper, ancient", "Ен на об/мин: простой, медь, древние");
        hint("calibrator.stressHeavy", "SU per RPM: iron and better", "Ен на об/мин: железные и лучше");
        hint("calibrator.enamelPerBall", "Boiled enamel for one ball", "Варёной эмали на один шар");
        for (String window : new String[]{"copper", "copperFine", "high", "highOvercharged", "highStrict", "low"}) {
            hint("calibrator." + window + ".min", "Slower than this: no ball", "Медленнее шар не делается");
            hint("calibrator." + window + ".max", window.equals("low") ? "Faster than this the ball breaks" : "Faster than this: no ball",
                    window.equals("low") ? "Быстрее шар ломается" : "Быстрее шар не делается");
            hint("calibrator." + window + ".exactMin", "Exact speed: fewer fail, more made", "Точная: меньше брака, больше шаров");
            hint("calibrator." + window + ".exactMax", "Exact speed: fewer fail, more made", "Точная: меньше брака, больше шаров");
        }
        hint("calibrator.copper", "Poké, Premier, Cherish, coloured", "Покебол, премьер, цветные");
        hint("calibrator.high", "Ultra, Fast, Heal, Luxury and more", "Ультра, фаст, хил, лакшери и другие");
        hint("calibrator.highOvercharged", "Quick, Timer, Repeat, Dive, Net, Dusk", "Квик, таймер, репит, дайв, нет, даск");
        flag("scrap.enabled", "The Calibrator can spoil a ball", "The Calibrator never spoils a ball",
                "Калибратор может испортить шар", "Калибратор никогда не портит шары");
        flag("yield.levers", "Die, enamel and exact speed give more", "They only save from failing",
                "Оснастка, эмаль и скорость дают больше", "Они только спасают от брака");
        hint("apothecaryVat", "What powers it and how much it uses", "От чего работает и сколько тратит");
        value("apothecaryVat.powerSource", "auto", "Energy with New Age, else a burner", "Энергия с New Age, иначе горелка");
        value("apothecaryVat.powerSource", "energy", "Energy gives tiers I to VI", "Энергия даёт ступени I-VI");
        value("apothecaryVat.powerSource", "heat", "A burner below: tier II or IV", "Горелка снизу: ступень II или IV");
        value("apothecaryVat.powerSource", "either", "The stronger of the two", "Что из двух сильнее");
        for (int tier = 1; tier <= 6; tier++) {
            hint("apothecaryVat.tier" + tier, "Energy needed for this tier", "Энергия для этой ступени");
        }
        hint("healingMachine", "Only with its energy switched on", "Только если включена её энергия");
        hint("healingMachine.emergencySeconds", "From empty to full without energy", "От пустой до полной без энергии");
        hint("healingMachine.poweredSeconds", "From empty to full with energy", "От пустой до полной с энергией");
        hint("healingMachine.fePerCharge", "A full machine is six units", "В полной машине шесть единиц");
        hint("healingMachine.maxReceive", "The most it takes from a cable", "Сколько берёт из кабеля, не больше");
        hint("restorationTank", "Slurry and energy", "Пульпа и энергия");
        hint("restorationTank.maxReceive", "The most it takes from a cable", "Сколько берёт из кабеля, не больше");
        hint("restorationTank.maxSpeedup", "How much faster with energy", "Во сколько раз быстрее с энергией");

        hint("workers", "Pokémon of a Pasture at Poké blocks", "Покемоны с пастбища у Поке-блоков");
        flag("workers.enabled", "Pokémon power Poké blocks", "All Poké blocks stand still",
                "Покемоны крутят Поке-блоки", "Все Поке-блоки стоят");
        flag("workers.visible", "Pokémon run and stand at the block", "They work but stroll by the Pasture",
                "Покемон бежит и стоит у блока", "Работают, но гуляют у пастбища");
        flag("workers.workWhenOwnerOffline", "They work while the owner is away", "They wait for their owner",
                "Работают, пока хозяина нет", "Ждут хозяина на сервере");
        hint("workers.maxPerDynamo", "How many Pokémon at one block", "Сколько покемонов у одного блока");
        hint("workers.suPerLevel", "Before type and stats count", "Без учёта типа и характеристик");
        hint("workers.berryMinutes", "How long one berry feeds one", "На сколько хватает одной ягоды");
        hint("workers.favouriteMultiplier", "If the whole crew likes it, lasts longer", "Дольше, если любит вся бригада");
        flag("workers.hearthNeedsBurner", "Superheats only with a Blaze Burner", "Superheats without a burner",
                "Перегрев только с горелкой", "Перегрев без горелки");
        hint("workers.heatPower", "Power to heat like a lit burner", "Сила, чтобы греть как горелка");
        hint("workers.superheatPower", "Power to heat like a seething one", "Сила, чтобы греть как раскалённая");
        hint("workers.icePower", "For one ice per second", "На один лёд в секунду");
        hint("workers.treadmillMaxWidth", "Wider Pokémon do not fit, in blocks", "В блоках: кто шире, не поместится");
    }

    private static void hint(String path, String en, String ru) {
        FmLang.both(KEY + path + ".hint", en, ru);
    }

    private static void value(String path, String value, String en, String ru) {
        hint(path, value, en, ru);
    }

    private static void hint(String path, String value, String en, String ru) {
        FmLang.both(KEY + path + ".hint." + value, en, ru);
    }

    private static void flag(String path, String enOn, String enOff, String ruOn, String ruOff) {
        hint(path, "on", enOn, ruOn);
        hint(path, "off", enOff, ruOff);
    }
}
