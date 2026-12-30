package dev.factoriomon.data;

import dev.factoriomon.FactorioMon;

import java.util.ArrayList;
import java.util.List;

/**
 * Texts that are not registry names: goggles, window names, JEI, info pages and Ponder scenes. Each entry goes to
 * en_us through Registrate and to ru_ru through {@link FmLang}. Ponder keys follow Ponder 1.0.82
 * ({@code PonderLocalization.langKeyForSpecific}): {@code <mod>.ponder.<scene>.header} and {@code .text_<n>},
 * numbered in the order the scene calls {@code text(...)}.
 */
public final class FmTexts {
    public static final String INFO_CALIBRATOR = key("jei.info.calibrator");
    public static final String INFO_DIE = key("jei.info.die");
    public static final String INFO_ENAMEL = key("jei.info.enamel");
    public static final String INFO_SCRAP_LOOP = key("jei.info.scrap_loop");
    public static final String INFO_WET_LID = key("jei.info.wet_lid");
    /** 0.5.0: the copper workshop before brass (base, core, mechanism) and the Saw filter with New Age. */
    public static final String INFO_COPPER_LINE = key("jei.info.copper_line");
    /** 0.6.0. */
    public static final String INFO_STAMP_PRESS = key("jei.info.stamp_press");
    /** 1.1.0. */
    public static final String INFO_POKE_SPRING = key("jei.info.poke_spring");
    public static final String INFO_POKE_GENERATOR = key("jei.info.poke_generator");
    public static final String INFO_POKEMON_RADAR = key("jei.info.pokemon_radar");
    public static final String INFO_POKE_FREEZER = key("jei.info.poke_freezer");
    public static final String INFO_POKE_HEARTH = key("jei.info.poke_hearth");
    public static final String INFO_POKE_TREADMILL = key("jei.info.poke_treadmill");
    public static final String INFO_POKE_DYNAMO = key("jei.info.poke_dynamo");
    public static final String INFO_BAKED_APRICORN = key("jei.info.baked_apricorn");
    /** 0.7.0. */
    public static final String INFO_APOTHECARY_VAT = key("jei.info.apothecary_vat");
    /** 1.0.1: the same page for a pack without Create: New Age (the Blaze Burner runs the vat). */
    public static final String INFO_APOTHECARY_VAT_BURNER = key("jei.info.apothecary_vat_burner");
    /** 0.5.0: a windmill whose speed follows the weather (Living Wind) can shatter ancient balls. */
    public static final String INFO_WIND = key("jei.info.wind_gusts");
    /** 0.4.0, cooking mode CREATE (DESIGN.md 17). */
    public static final String INFO_CARAMEL = key("jei.info.caramel");
    public static final String TOOLTIP_POT_OFF = key("tooltip.campfire_pot_off");
    public static final String TOOLTIP_BALL_LINES = key("tooltip.ball_production_lines");
    /** 1.1.0: the plain Poké Ball, while our starter recipe is on. */
    public static final String TOOLTIP_STARTER_BALL = key("tooltip.starter_poke_ball");

    /** Ponder scene: id, English and Russian title, then its texts in order of appearance. */
    public record Scene(String id, String titleEn, String titleRu, List<String[]> texts) {
        public String text(int index) {
            return texts.get(index)[0];
        }

        public int size() {
            return texts.size();
        }
    }

    public static final Scene PONDER_BASICS = scene("calibrator_basics", "Calibrating Poké Balls", "Калибровка шаров",
            "The Ball Calibrator turns uncalibrated balls into finished Poké Balls",
            "Калибратор шаров превращает неоткалиброванные шары в готовые покеболы",
            "Power it with a shaft from the back or from below",
            "Вал подводится сзади или снизу",
            "Insert balls from the top: funnels, chutes, Mechanical Arms, or by hand",
            "Шары подаются сверху: шлюзом, жёлобом, механической рукой или вручную",
            "Every ball has its RPM window. Below the window the Calibrator waits",
            "У каждого шара своё окно оборотов. Ниже окна Калибратор ждёт",
            "Ancient balls use the low window, 32 to 64 RPM; modern copper balls have their own copper windows",
            "Древние шары калибруются на низких оборотах, от 32 до 64 об/мин; у современных медных — свои медные окна",
            "Above its window an ancient ball shatters into a Splintered Ancient Casing",
            "Выше своего окна древний шар раскалывается в расколотый древний корпус",
            "Iron and overcharged balls need the high windows, 192 to 256 RPM, with different exact windows; elite balls need 232 to 252 RPM; the Calibrator then takes four times the stress",
            "Железным и заряженным шарам нужны высокие обороты, от 192 до 256 об/мин, у каждых своё точное окно; элитным — от 232 до 252; нагрузка Калибратора тогда вчетверо выше",
            "Finished balls and scrap gather in the output buffer: take them with funnels on the sides or by hand",
            "Готовые шары и брак копятся в выходном буфере: забирайте их шлюзами сбоку или рукой",
            "Engineer's Goggles show the window, the status and the scrap chance",
            "Инженерные очки показывают окно, состояние и шанс брака");

    public static final Scene PONDER_LEVERS = scene("calibrator_levers", "Zero Scrap", "Ноль брака",
            "A calibration can fail: the ball becomes a deformed casing",
            "Калибровка может не удаться: шар становится деформированным корпусом",
            "Three levers lower the scrap chance and raise the yield",
            "Три рычага снижают брак и повышают выход",
            "Most modern balls lose all scrap with any two levers. Level, Heavy, Dusk, Timer, Quick and ancient balls need all three",
            "Большинству современных шаров хватает любых двух рычагов, чтобы брака не было. Левелболу, Хэвиболу, Даскболу, Таймерболу, Квикболу и древним шарам нужны все три",
            "Lever 1: right-click with a Precision Calibration Die. Sneak-click with an empty hand to take it back",
            "Рычаг 1: ПКМ прецизионной оснасткой. Снять её — ПКМ пустой рукой с Shift",
            "Lever 2: Boiled Enamel in the tank, 10 mB per ball. Pipes connect on any side except the shaft",
            "Рычаг 2: варёная эмаль в баке, 10 мВ на шар. Трубы подключаются с любой стороны, кроме вала",
            "Lever 3: the exact window inside the RPM window. Cogwheels cannot hit it, a Rotation Speed Controller can",
            "Рычаг 3: точное окно внутри окна оборотов. Шестернями в него не попасть, нужен регулятор скорости вращения",
            "With all three levers there is no scrap at all, and the yield is the highest",
            "Со всеми тремя рычагами брака нет совсем, а выход наибольший",
            "Elite balls never fail",
            "Элитные шары никогда не уходят в брак");

    public static final Scene PONDER_SCRAP_LOOP = scene("calibrator_scrap_loop", "The Scrap Loop", "Петля брака",
            "Balls and scrap leave through the same output buffer",
            "Шары и брак выходят из одного выходного буфера",
            "A Brass Funnel filtered to deformed casings takes only the scrap",
            "Латунный шлюз с фильтром по деформированным корпусам забирает только брак",
            "Crushing Wheels turn the casings back into most of their metal and some apricorn crumb",
            "Дробильные колёса возвращают из корпусов большую часть металла и крошку априкорна",
            "Another funnel collects the finished balls",
            "Другой шлюз забирает готовые шары");

    /** 0.6.0: the Stamp Press (also shown for the Ball Stamp). */
    public static final Scene PONDER_STAMP_PRESS = scene("stamp_press", "Stamping Ball Blanks", "Штамповка заготовок",
            "A Ball Stamp turns a Mechanical Press into a Stamp Press",
            "Штамп основы шара превращает механический пресс в штамп-пресс",
            "Right-click the Press with the stamp, or craft the two together on a crafting table",
            "ПКМ штампом по прессу — или крафт пресса со штампом на верстаке",
            "Like a Press, it works over a Depot or a Belt",
            "Как и обычный пресс, он работает над депо или конвейером",
            "A copper ingot becomes a Stamped Copper Blank. A Mechanical Saw then cuts it into a Copper Ball Base",
            "Медный слиток становится штампованной медной заготовкой. Механическая пила режет её в медную основу шара",
            "It also stamps the sheets of the higher tiers: iron, overcharged golden (brass without Create: New Age) and sturdy",
            "Листы старших ярусов он тоже штампует: железный, заряженный золотой (без Create: New Age — латунный) и прочный",
            "It only stamps: no ordinary pressing recipes, and it does nothing over a Basin",
            "Он только штампует: обычных рецептов пресса не делает и над чашей не работает");

    /** 1.1.0: the Pokémon at work (WorkerScenes). */
    public static final Scene PONDER_POKE_DYNAMO = scene("poke_dynamo", "Pokémon Turn the Shaft", "Покемоны крутят вал",
            "Place the Poké Dynamo against a Pasture. The shaft comes out of its front, where the Poké Ball is",
            "Поставьте Поке-динамо вплотную к пастбищу. Вал выходит спереди, из покебола",
            "Fighting and Ground Pokémon tied to the Pasture turn it, Rock and Steel ones a little weaker. Up to four work at one dynamo",
            "Его крутят привязанные к пастбищу боевые и земляные покемоны, каменные и стальные чуть слабее. У одного динамо работает до четырёх",
            "The speed is always 32 RPM. A higher level and a higher base Attack give more stress capacity",
            "Скорость всегда 32 об/мин. Чем выше уровень и базовая атака, тем больше запас нагрузки",
            "Give them berries by hand, with a funnel or a Mechanical Arm. A hungry crew works at half strength",
            "Давайте ягоды рукой, шлюзом или механической рукой. Голодная бригада работает вполсилы",
            "A berry that suits their nature lasts longer. The goggles show who likes which taste",
            "Ягоды по характеру хватает дольше. Инженерные очки показывают, кто какой вкус любит",
            "Four Pokémon of one species pull together and get a bonus",
            "Четверо одного вида работают слаженно и получают бонус",
            "The slot on top changes the direction",
            "Направление вращения меняется на верхней грани",
            "A redstone signal gives the crew a break",
            "Сигнал редстоуна отправляет бригаду на перерыв");

    /** 1.2.0 (PLAN_120 5). */
    public static final Scene PONDER_POKE_TREADMILL = scene("poke_treadmill", "A Pokémon on the Run", "Покемон на бегу",
            "The Poké Treadmill is two blocks long. Put its open end against a Pasture. The shaft goes across that half",
            "Поке-дорожка длиной в два блока. Поставьте её открытым концом к пастбищу. Вал проходит поперёк этой половины",
            "One Pokémon tied to the Pasture runs on it and turns the shaft. Any type will do, as long as it walks and fits",
            "По ней бежит один привязанный к пастбищу покемон и крутит вал. Годится любой тип, лишь бы он ходил по земле и помещался",
            "The speed is always 32 RPM. A higher level and a higher base Speed give more stress capacity",
            "Скорость вала всегда 32 об/мин. Чем выше уровень и базовая скорость покемона, тем больше запас нагрузки",
            "It wants berries like every worker, by hand, with a funnel or a Mechanical Arm. A hungry runner only walks, at half strength",
            "Ягоды ему нужны, как всем рабочим: рукой, шлюзом или механической рукой. Голодный бегун идёт шагом и работает вполсилы",
            "A redstone signal gives it a break",
            "Сигнал редстоуна отправляет его на перерыв");

    public static final Scene PONDER_POKE_HEARTH = scene("poke_hearth", "Fire Pokémon Keep It Hot", "Огненные покемоны греют",
            "Place the Poké Hearth against a Pasture. Fire Pokémon tied to it keep the fire going",
            "Поставьте Поке-очаг вплотную к пастбищу. Огонь поддерживают привязанные к нему огненные покемоны",
            "It heats what stands on it: a Basin, the Apothecary Vat or the boiler of a Steam Engine",
            "Он греет то, что стоит сверху: чашу, Аптечный чан или котёл парового двигателя",
            "A weak crew only keeps embers: passive heat",
            "Слабая бригада лишь держит угли тлеющими: это пассивный нагрев",
            "A stronger one heats like a lit Blaze Burner. Level and base Special Attack count",
            "Бригада посильнее греет как горящая горелка всполоха. Важны уровень и базовая спец. атака",
            "That is its limit, and a boiler gets only passive heat, until you set a Blaze Burner into it",
            "Это его предел, а котлу достаётся лишь пассивный нагрев, пока вы не вставите в очаг горелку всполоха",
            "Now a boiler gets the full heat, and a full crew of high level superheats the hearth. Superheating takes twice the berries",
            "Теперь котёл получает полное тепло, а полная бригада высокого уровня раскаляет очаг до предела. На перегрев уходит вдвое больше ягод",
            "Berries work as in the Poké Dynamo: a hungry crew has half the power",
            "Ягоды работают как у Поке-динамо: у голодной бригады половина силы",
            "A redstone signal puts the fire out",
            "Сигнал редстоуна гасит огонь");

    /** 1.3.0: only registered with Create: New Age. The numbers are checked in PokeHearthGameTests. */
    public static final Scene PONDER_POKE_HEARTH_PIPES = scene("poke_hearth_pipes", "Heat Pipes on a Poké Hearth", "Тепловые трубы на Поке-очаге",
            "A Heat Pipe of Create: New Age standing on a Poké Hearth takes its heat, as it does from a Blaze Burner",
            "Тепловая труба из Create: New Age, стоящая на Поке-очаге, берёт его тепло, как от горелки всполоха",
            "Without a burner the hearth only warms it: about 5 degrees a second, however strong the crew is",
            "Без горелки очаг её лишь подогревает: около 5 градусов в секунду, какой бы сильной ни была бригада",
            "With a Blaze Burner set in, the pipe gains about 23 degrees a second",
            "Со вставленной горелкой всполоха труба получает около 23 градусов в секунду",
            "A superheating hearth gives about 41 degrees a second",
            "Раскалённый до предела очаг даёт около 41 градуса в секунду",
            "Pipes carry the heat on. A Stirling Engine takes it only from a pipe below",
            "Трубы несут тепло дальше. Двигатель Стирлинга берёт его только от трубы под собой",
            "The engine burns 50 degrees a second or more. One superheating hearth turns it with short breaks, two keep it going",
            "Двигатель тратит от 50 градусов в секунду. Один раскалённый очаг крутит его с короткими перерывами, два — без остановки");

    public static final Scene PONDER_POKE_WATER = scene("poke_water", "Water and Ice by Pokémon", "Вода и лёд от покемонов",
            "Water Pokémon tied to a Pasture fill a Poké Spring placed against it",
            "Привязанные к пастбищу водные покемоны наполняют Поке-родник, поставленный вплотную",
            "It hands the water to a tank on top by itself. Pipes and buckets take it from any side",
            "Баку сверху он отдаёт воду сам. Трубы и вёдра берут её с любой стороны",
            "In a Poké Freezer Ice Pokémon turn water into ice, 1000 mB for each block",
            "В Поке-морозильнике ледяные покемоны превращают воду в лёд, по 1000 мВ на блок",
            "Take the ice with an empty hand or a funnel. In a Mixer, ice and 1000 mB of lava make obsidian",
            "Лёд забирайте пустой рукой или шлюзом. В миксере лёд и 1000 мВ лавы дают обсидиан",
            "Both want berries, and both rest on a redstone signal, as the Poké Dynamo does",
            "Обоим нужны ягоды, и оба отдыхают по сигналу редстоуна, как и Поке-динамо");

    public static final Scene PONDER_POKE_GENERATOR = scene("poke_generator", "Energy from Pokémon", "Энергия от покемонов",
            "Electric Pokémon tied to a Pasture charge a Poké Generator placed against it",
            "Привязанные к пастбищу электрические покемоны заряжают Поке-генератор, поставленный вплотную",
            "It hands the energy (FE) to every machine and connector that touches it",
            "Он сам отдаёт энергию (FE) всем машинам и коннекторам, которые его касаются",
            "A Restoration Tank with energy brings a fossil back to life faster",
            "С энергией восстанавливающий резервуар оживляет окаменелость быстрее",
            "Machines of Create: New Age and other mods that run on FE take it too",
            "Машины Create: New Age и других модов, работающие на FE, тоже её берут",
            "Berries keep the crew at full power. A full generator rests and eats nothing",
            "Ягоды держат бригаду в полной силе. Заполненный генератор отдыхает и ягод не тратит");

    // 1.1.0: what the mod does without a block of its own: the way of a ball, crops, logistics, machines, a whole farm
    public static final Scene PONDER_BALL_LINE = scene("ball_line", "From Apricorn to Poké Ball", "От априкорна до покебола",
            "A Mechanical Mixer makes 1500 mB of sap from an apricorn and 1000 mB of water. The washed apricorn is left over",
            "Механический смешиватель делает из априкорна и 1000 мВ воды 1500 мВ априсока. Остаётся мытый априкорн",
            "A Mechanical Saw cuts the washed apricorn into two blank lids",
            "Механическая пила режет мытый априкорн на две пустые крышки",
            "A Spout coats each lid with 100 mB of sap. A Poké Ball needs a red one and a white one",
            "Дозатор покрывает каждую крышку 100 мВ априсока. Для покебола нужны красная и белая",
            "Fire the wet lids on a campfire, or in the stream of a fan blowing through fire or lava. A furnace does not take them",
            "Обожгите сырые крышки на костре или в потоке вентилятора за огнём или лавой. Печь их не берёт",
            "The middle of the ball is a copper mechanism. It starts with a copper ingot under a Stamp Press; JEI shows every step",
            "Середина шара — медный механизм. Он начинается с медного слитка под штамп-прессом; все шаги показывает JEI",
            "A Mechanical Press over a Basin joins the mechanism and both lids into an uncalibrated ball",
            "Механический пресс над чашей соединяет механизм и обе крышки в неоткалиброванный шар",
            "The Ball Calibrator finishes it: from two to four Poké Balls out of one",
            "Калибратор шаров завершает дело: из одного выходит от двух до четырёх покеболов",
            "Other balls go the same way with their own lids and mechanisms",
            "Остальные шары проходят тот же путь со своими крышками и механизмами");

    public static final Scene PONDER_HARVEST = scene("cobblemon_harvest", "Harvesting Cobblemon Crops", "Сбор урожая Cobblemon",
            "Mechanical Harvesters on a moving contraption pick the crops of Cobblemon",
            "Механические комбайны на движущейся конструкции собирают урожай Cobblemon",
            "They take only ripe apricorns. The apricorn stays on the tree and grows again, and the leaves are spared",
            "Априкорны они берут только спелые. Априкорн остаётся на дереве и растёт заново, листья не срезаются",
            "Of ripe Hearty Grains the top half is reaped, the bottom half grows again. Unripe ones are left alone",
            "У спелых сытных злаков срезается верхняя половина, нижняя растёт заново. Незрелые не трогаются",
            "The harvest goes into a chest on the contraption. A gilded chest works too",
            "Урожай складывается в сундук на конструкции. Подходит и позолоченный сундук",
            "Ripe berries and Revival Herbs are harvested too: a bush goes back to flowering, a herb regrows from the start",
            "Собираются и спелые ягоды, и оживляющая зелень: куст возвращается к цветению, зелень отрастает с нуля",
            "Tumblestone clusters are picked too. One stone is planted back and grows again beside lava or a magma block",
            "Собираются и друзы кувыркамня. Один камень сажается обратно и снова растёт рядом с лавой или блоком магмы");

    public static final Scene PONDER_LOGISTICS = scene("cobblemon_logistics", "Moving Items Between Cobblemon Blocks", "Предметы и блоки Cobblemon",
            "Funnels and chutes fill a gilded chest from any side but the bottom",
            "Шлюзы и жёлобы наполняют позолоченный сундук с любой стороны, кроме низа",
            "They empty it only from below",
            "Забирают они из него только снизу",
            "A Mechanical Arm reaches into the whole chest",
            "Механическая рука достаёт до всего сундука",
            "Ingredients go into the campfire pot, seasonings only from above. Only the finished dish comes out",
            "В котелок кладутся ингредиенты, приправы — только сверху. Наружу выходит только готовое блюдо",
            "The Fossil Analyzer takes fossils one at a time",
            "Анализатор окаменелостей берёт окаменелости по одной");

    public static final Scene PONDER_TM_MACHINE = scene("tm_machine", "Printing TMs with Create", "Печать ТМ с помощью Create",
            "Choose a move in the TM Machine once, by hand. It remembers the move",
            "Приём в ТМ станке выбирается один раз, вручную. Станок его запоминает",
            "With a redstone signal the machine prints one TM after another. Machines can load it only while the signal is on",
            "С сигналом редстоуна станок печатает ТМ одну за другой. Загружать его механизмами можно, только пока сигнал включён",
            "A Mechanical Arm brings Blank TMs and the ingredients of the move. Funnels and chutes can do it too",
            "Механическая рука приносит пустые ТМ и ингредиенты приёма. Подойдут и шлюзы с жёлобами",
            "Take finished TMs out with a funnel, a chute or another arm",
            "Готовые ТМ забирайте шлюзом, жёлобом или второй рукой",
            "A Display Link shows what is being printed and what is missing",
            "Передатчик информации показывает, что печатается и чего не хватает");

    public static final Scene PONDER_TRAIN_CONDUCTOR = scene("train_conductor", "A Pokémon as the Train Conductor", "Покемон-машинист",
            "A wild Pokémon can drive a train. It sits in front of the Train Controls",
            "Дикий покемон может вести поезд. Он сидит перед контроллером поезда",
            "Bring it on a Lead, right-click the seat, then assemble the train at a station",
            "Приведите его на поводке, нажмите ПКМ по сиденью, а потом соберите поезд на станции",
            "Give it a Train Schedule, and the train sets off. An empty hand takes the schedule back",
            "Вручите ему расписание, и поезд отправится. Пустой рукой расписание забирают",
            "A wild conductor stays on the train even when you are far away. A Pokémon of your own goes back into its Poké Ball",
            "Дикий машинист остаётся в поезде, даже когда вы далеко. Ваш собственный покемон вернётся в шар");

    public static final Scene PONDER_MACHINES = scene("cobblemon_machines", "Feeding the Machines of Cobblemon", "Питание машин Cobblemon",
            "Organic Slurry is mixed in a Basin from water, Bone Meal and berries, apricorns or other plants",
            "Питательная пульпа смешивается в чаше из воды, костной муки и ягод, априкорнов или других растений",
            "The Restoration Tank takes it from pipes and Spouts instead of single items. By default 3200 mB fill it up",
            "Восстанавливающий резервуар берёт её из труб и дозаторов вместо отдельных предметов. По умолчанию полный резервуар — 3200 мВ",
            "The tank also takes energy (FE), for example from a Poké Generator, and works faster",
            "Резервуар берёт ещё и энергию (FE), например от Поке-генератора, и работает быстрее",
            "The Healing Machine can charge from energy too. This is off by default: turn it on in the settings of the mod",
            "Лечебная машина тоже может заряжаться от энергии. По умолчанию это выключено: включите в настройках мода",
            "A Display Link reads the charge, the progress of the tank and the number of Pokémon in a Pasture",
            "Передатчик информации считывает заряд, ход работы резервуара и число покемонов на пастбище");

    public static final Scene PONDER_POKE_FARM = scene("poke_farm", "A Steam Engine Run by Pokémon", "Паровой двигатель на покемонах",
            "One Pasture can serve several blocks: here a Poké Hearth under a boiler and a Poké Spring",
            "Одно пастбище обслуживает несколько блоков: здесь Поке-очаг под котлом и Поке-родник",
            "Both live on berries. Pick them with Mechanical Harvesters and bring them to the funnels",
            "Оба работают на ягодах. Собирайте их механическими комбайнами и подводите к шлюзам",
            "Water Pokémon fill the spring, and a Mechanical Pump lifts the water into the boiler",
            "Водные покемоны наполняют родник, а механическая помпа поднимает воду в котёл",
            "Fire Pokémon heat it. With a Blaze Burner set into the hearth, a crew that burns like one gives one level of the boiler",
            "Огненные покемоны греют его. Если в очаг вставлена горелка всполоха, бригада, которая греет как горящая горелка, даёт один уровень котла",
            "Each level also needs four tanks and 10 mB of water per tick. A crew of about level 50 brings water for four levels",
            "Каждому уровню нужны ещё четыре бака и 10 мВ воды в тик. Бригада примерно 50 уровня даёт воду на четыре уровня",
            "One level carries up to 16384 SU, far more than a Poké Dynamo",
            "Один уровень тянет до 16384 ен, намного больше, чем Поке-динамо");

    /** 0.7.1: the Apothecary Vat, nine texts in the order the scene shows them (VatScenes). */
    public static final Scene PONDER_APOTHECARY_VAT = scene("apothecary_vat", "Brewing in the Apothecary Vat", "Варка в аптечном чане",
            "Place the Apothecary Vat and turn the shaft on its top. It works from 32 RPM; a faster shaft shortens the brew, up to twice as fast at 256 RPM",
            "Поставьте аптечный чан и вращайте вал на его крышке. Он работает от 32 об/мин; чем быстрее вал, тем короче варка, до ×2 на 256 об/мин",
            "Water goes in by a bucket or by a Create pipe from any side except the top. The tank holds 4000 mB and takes only water",
            "Вода подаётся ведром или трубой Create с любой стороны, кроме верха. Бак вмещает 4000 мВ и принимает только воду",
            "Power the vat with energy (FE) from any side. It takes the draw of its tier and climbs a tier when the supply keeps up",
            "Подайте на чан энергию (FE) с любой стороны. Он берёт расход своей ступени и поднимается выше, пока поток держит нагрузку",
            "Tiers I to VI draw 24, 80, 512, 1536, 3072 and 6144 FE/t and brew ×1, ×1.5, ×2, ×3, ×4 and ×5 faster: the thicker the stream, the faster the brew",
            "Ступени I–VI берут 24, 80, 512, 1536, 3072 и 6144 FE/т и варят в ×1, ×1,5, ×2, ×3, ×4 и ×5 быстрее: чем мощнее поток, тем быстрее варка",
            "A Blaze Burner below runs the vat: lit is tier II, seething is tier IV",
            "Чан питает горелка всполоха снизу: горящая даёт ступень II, раскалённая — IV",
            "Put the ingredients in from any side: by hand, a funnel, a chute or a belt. There are nine input slots",
            "Ингредиенты кладутся с любой стороны: рукой, шлюзом, жёлобом или конвейером. Входных слотов девять",
            "The vat brews only an exact mix: the contents must be one recipe taken a whole number of times. A mix of two recipes or a stray item gives No recipe",
            "Чан варит только строгую смесь: содержимое должно быть ровно одним рецептом, взятым целое число раз. Смесь двух рецептов или лишний предмет — статус «Нет рецепта»",
            "Shift + right-click with an empty hand throws the extra out: it returns every ingredient you put in",
            "Shift + ПКМ пустой рукой сбрасывает лишнее: все вложенные ингредиенты возвращаются",
            "The result lands in the four output slots. Take it with an empty right-click or let a funnel or a hopper pull it out",
            "Результат ложится в четыре выходных слота. Заберите его ПКМ пустой рукой или вытяните шлюзом или воронкой");

    /** 0.9.0 (PLAN_090 6.3): packages, Factory Gauges and a Display Link at the vat; the schematic is a copy of the vat's. */
    public static final Scene PONDER_VAT_LOGISTICS = scene("vat_logistics", "Feeding the Vat by Packages", "Подача в чан посылками",
            "A Create Packager can unpack a package into the vat; so can a Frogport on a chain. A Factory Gauge set to a vat recipe orders exactly the ingredients of that recipe",
            "Упаковщик Create распаковывает посылку в чан; так же работает и Frogport на цепи. Заводской датчик с рецептом чана заказывает ровно ингредиенты этого рецепта",
            "The vat takes a package only if everything in it belongs to one recipe, together with what is already inside, and everything fits the nine slots",
            "Чан берёт посылку, только если всё в ней вместе с уже лежащим внутри относится к одному рецепту и влезает в девять слотов",
            "A package that mixes two recipes, or holds an item no recipe takes, is refused: it stays at the Packager and nothing is lost",
            "Посылка, смешивающая два рецепта или содержащая лишний предмет, отклоняется: она остаётся у упаковщика, и ничего не теряется",
            "A Display Link on the vat shows its status, progress and water, so the Factory Gauge can wait for the result",
            "Передатчик информации на чане показывает статус, ход варки и воду, так что датчик может дождаться результата");

    public static final Scene PONDER_POKEMON_RADAR = scene("pokemon_radar", "Charging and Using the Pokémon Radar", "Зарядка и работа радара покемонов",
            "The Pokémon Radar runs on energy (FE). Lay it on a Depot that touches a Poké Generator, and it charges there",
            "Радар покемонов работает на энергии (FE). Положите его на депо вплотную к Поке-генератору, и он зарядится",
            "Goggles on the generator show how full the radar is",
            "Очки, наведённые на генератор, показывают, насколько заряжен радар",
            "In a hurry, right-click the generator with the radar: it takes the energy stored there at once",
            "Если спешите, нажмите радаром ПКМ по генератору: он сразу заберёт накопленную там энергию",
            "Right-click the air to open the map: the land around you and the Pokémon on it. It takes 20 FE per tick",
            "ПКМ в воздух открывает карту: местность вокруг и покемонов на ней. Она тратит 20 FE в тик",
            "Click a Pokémon on the map, and a beam of light follows it. Only you see it, and it costs 25,000 FE",
            "Нажмите на покемона на карте, и за ним пойдёт луч света. Его видите только вы, стоит он 25 000 FE",
            "The map shows rare Pokémon. The Poké Ball in its corner adds any other one by name",
            "На карте видны редкие покемоны. Покебол в её углу добавляет любого другого по имени");

    public static final Scene PONDER_RADAR_ENERGISER = scene("radar_energiser", "Charging the Radar with an Energiser", "Зарядка радара электризатором",
            "An Energiser of Create: New Age charges the Pokémon Radar on a Depot or a belt under it",
            "Электризатор из Create: New Age заряжает радар покемонов на депо или конвейере под ним",
            "It needs rotation and energy (FE). The faster it turns and the higher its tier, the faster it charges",
            "Ему нужны вращение и энергия (FE). Чем быстрее вращение и выше уровень электризатора, тем быстрее зарядка",
            "A Poké Generator that touches the Energiser gives it the energy. Any other source of FE works too",
            "Поке-генератор вплотную к электризатору даёт ему энергию. Подойдёт и любой другой источник FE",
            "The radar keeps the energy it already had. On a belt it waits until it is full, then moves on",
            "Прежний заряд радара сохраняется. На конвейере он ждёт полной зарядки и едет дальше");

    public static final List<Scene> PONDER_SCENES = List.of(PONDER_BASICS, PONDER_LEVERS, PONDER_SCRAP_LOOP, PONDER_STAMP_PRESS,
            PONDER_APOTHECARY_VAT, PONDER_VAT_LOGISTICS, PONDER_POKE_DYNAMO, PONDER_POKE_TREADMILL, PONDER_POKE_HEARTH, PONDER_POKE_HEARTH_PIPES, PONDER_POKE_WATER, PONDER_POKE_GENERATOR, PONDER_POKEMON_RADAR, PONDER_RADAR_ENERGISER,
            PONDER_BALL_LINE, PONDER_HARVEST, PONDER_LOGISTICS, PONDER_MACHINES, PONDER_TM_MACHINE, PONDER_TRAIN_CONDUCTOR, PONDER_POKE_FARM);

    private FmTexts() {
    }

    private static String key(String path) {
        return FactorioMon.ID + "." + path;
    }

    private static Scene scene(String id, String titleEn, String titleRu, String... pairs) {
        List<String[]> texts = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            texts.add(new String[]{pairs[i], pairs[i + 1]});
        }
        return new Scene(id, titleEn, titleRu, List.copyOf(texts));
    }

    /** Registers every text; called from the mod constructor (see {@link FmDataGen#init()}). */
    static void register() {
        FmLang.both(key("radar.controls"), "Drag to orbit · Scroll to zoom · Right-click to reset", "ЛКМ — вращение · Колесо — масштаб · ПКМ — сброс");
        FmLang.both(key("radar.starting"), "Starting the Pokémon Radar", "Включение радара покемонов");
        FmLang.both(key("radar.kind.legendary"), "Legendary", "Легендарные");
        FmLang.both(key("radar.kind.mythical"), "Mythical", "Мифические");
        FmLang.both(key("radar.kind.ultra"), "Ultra Beasts", "Ультрачудовища");
        FmLang.both(key("radar.kind.paradox"), "Paradox", "Парадоксы");
        FmLang.both(key("radar.spawns_ask"), "Who can appear here?", "Кто тут появляется?");
        FmLang.both(key("radar.spawns_look"), "Look around", "Посмотреть вокруг");
        FmLang.both(key("radar.spawns_cost"), "3×3 chunks around you · 500,000 FE", "3×3 чанка вокруг вас · 500 000 FE");
        FmLang.both(key("radar.spawns_now"), "Of all that appear here now", "Из всех, кто сейчас появляется");
        FmLang.both(key("radar.spawns_none"), "Nobody rare right now", "Сейчас никого из редких");
        FmLang.both(key("radar.spawns_never"), "They never appear by themselves", "Сами они в этом мире не появляются");
        FmLang.both(key("radar.spawns_low"), "Needs half of the charge", "Нужна половина заряда");
        FmLang.both(key("radar.spawns_off"), "No wild Pokémon in this world", "В этом мире нет диких покемонов");
        FmLang.both(key("radar.spawns_kinds"), "Turn on at least one kind", "Включите хотя бы один вид");
        FmLang.both(key("radar.outdoors"), "Surface", "Поверхность");
        FmLang.both(key("radar.indoors"), "Your level", "Ваш уровень");
        FmLang.both(key("radar.level_up"), "Level above · Up arrow", "Уровень выше · стрелка вверх");
        FmLang.both(key("radar.level_down"), "Level below · Down arrow", "Уровень ниже · стрелка вниз");
        FmLang.both(key("radar.beam_cost"), "Click a Pokémon to track it · 25,000 FE", "Нажмите на покемона для слежения · 25 000 FE");
        FmLang.both(key("radar.low_beam"), "Not enough charge for a beam · 25,000 FE", "Не хватает заряда на луч · 25 000 FE");
        FmLang.both(key("radar.level"), "Lv. %s", "Ур. %s");
        FmLang.both(key("radar.normal"), "Ordinary", "Обычный");
        FmLang.both(key("radar.legendary"), "Legendary", "Легендарный");
        FmLang.both(key("radar.mythical"), "Mythical", "Мифический");
        FmLang.both(key("radar.ultra"), "Ultra Beast", "Ультрачудовище");
        FmLang.both(key("radar.paradox"), "Paradox", "Парадокс");
        FmLang.both(key("radar.shiny"), "Shiny", "Шайни");
        FmLang.both(key("radar.range"), "Distance · %s m", "Расстояние · %s м");
        FmLang.both(key("radar.above"), "%s m above you", "Выше на %s м");
        FmLang.both(key("radar.below"), "%s m below you", "Ниже на %s м");
        FmLang.both(key("radar.same_height"), "Same elevation", "На вашей высоте");
        FmLang.both(key("radar.energy"), "%s / %s FE", "%s / %s FE");
        FmLang.both(key("radar.disabled"), "Radar disabled on this server", "Радар отключён на сервере");
        FmLang.both(key("radar.empty"), "Radar is empty. Put it on a Depot beside a Poké Generator", "Радар разряжен. Положите его на депо рядом с Поке-генератором");
        FmLang.both(key("radar.charge"), "Charges on a Depot beside a Poké Generator", "Заряжается на депо рядом с Поке-генератором");
        FmLang.both(key("radar.charge_new_age"), "Charges on a Depot beside a Poké Generator or under an Energiser",
                "Заряжается на депо рядом с Поке-генератором или под электризатором");
        FmLang.both(key("radar.source_empty"), "No energy in this block", "В этом блоке нет энергии");
        FmLang.both(key("radar.none"), "No rare Pokémon nearby", "Редких покемонов рядом нет");
        FmLang.both(key("radar.none_choose"), "Nobody nearby · Add your own with the Poké Ball", "Рядом никого · Добавьте своего через покебол");
        FmLang.both(key("radar.add"), "Add your own Pokémon", "Добавить своего покемона");
        FmLang.both(key("radar.own"), "Your Pokémon on the map: %s", "Ваши покемоны на карте: %s");
        FmLang.both(key("radar.search"), "Pokémon name", "Имя покемона");
        FmLang.both(key("radar.search_empty"), "Type a name to add it", "Введите имя, чтобы добавить");
        FmLang.both(key("radar.search_none"), "No such Pokémon", "Нет такого покемона");
        FmLang.both(key("radar.own_hint"), "The Poké Ball on the map adds your own Pokémon", "Покебол на карте добавляет своего покемона");
        FmLang.both(key("radar.beyond"), "Beyond the map: %s · %s m", "За краем карты: %s · %s м");
        FmLang.both(key("radar.choose"), "The spyglass on the map tells who can appear here",
                "Подзорная труба на карте подскажет, кто тут появляется");
        // Window names (recipe "window": low, high, high_strict, copper, copper_fine, high_overcharged, or fixed numbers = custom);
        // used as «%s: 32–64 об/мин»
        FmLang.both(key("window.low"), "Low", "Низкие");
        FmLang.both(key("window.high"), "High", "Высокие");
        FmLang.both(key("window.high_overcharged"), "Overcharged", "Заряженные");
        FmLang.both(key("window.high_strict"), "Strict", "Строгие");
        FmLang.both(key("window.copper"), "Copper", "Медные");
        FmLang.both(key("window.copper_fine"), "Improved copper", "Улучшенные медные");
        FmLang.both(key("window.custom"), "Custom", "Особые");

        // Goggles
        g("title", "Ball Calibrator:", "Калибратор шаров:");
        g("speed", "Speed: %s RPM", "Скорость: %s об/мин");
        g("idle", "No ball inside", "Шара нет");
        g("no_recipe", "This item cannot be calibrated", "Этот предмет не калибруется");
        g("window", "%s window: %s–%s RPM", "%s обороты: %s–%s об/мин");
        g("exact", "Exact window: %s–%s RPM", "Точное окно: %s–%s об/мин");
        g("status.stopped", "Not turning", "Не вращается");
        g("status.below", "Below the window: waiting", "Ниже окна: ожидание");
        g("status.in_window", "In the window", "В окне");
        g("status.exact_window", "In the exact window", "В точном окне");
        g("status.overspeed_reject", "Too fast: ball not taken", "Перекрутка: шар не берётся");
        g("status.overspeed_destroy", "Too fast: the ball will shatter!", "Перекрутка: шар расколется!");
        g("levers", "Levers: %s of %s", "Рычаги: %s из %s");
        g("lever.die", "Precision die", "Прецизионная оснастка");
        g("lever.enamel", "Boiled enamel", "Варёная эмаль");
        g("lever.exact", "Exact window", "Точное окно");
        g("scrap", "Scrap chance: %s", "Шанс брака: %s");
        g("yield", "Yield: %s", "Выход: %s шт.");
        g("progress", "Progress: %s%%", "Готовность: %s %%");
        g("enamel", "Boiled enamel: %s / %s mB", "Варёная эмаль: %s / %s мВ");
        g("die.installed", "Die installed", "Оснастка установлена");
        g("die.missing", "No die", "Оснастки нет");
        g("mode.light", "Light mode: %s SU per RPM", "Лёгкий режим: %s ен на об/мин");
        g("mode.heavy", "Heavy mode: %s SU per RPM", "Тяжёлый режим: %s ен на об/мин");

        // JEI category
        j("title", "Calibration", "Калибровка");
        j("window", "%s: %s–%s RPM", "%s: %s–%s об/мин");
        j("exact", "Exact: %s–%s RPM", "Точно: %s–%s об/мин");
        j("scrap_short", "Scrap: %s", "Брак: %s");
        j("scrap", "Scrap chance without levers: %s", "Шанс брака без рычагов: %s");
        j("scrap_at", "With %s levers: %s", "С рычагами (%s): %s");
        j("yield", "Yield: %s to %s", "Выход: от %s до %s");
        j("yield_at", "With %s levers: %s", "С рычагами (%s): %s");
        j("zero_scrap", "No scrap from %s levers on", "Брака нет начиная с рычагов: %s");
        j("no_dupe", "Never duplicated: always 1 ball", "Без дюпа: всегда 1 шар");
        j("stress", "Stress: %s SU per RPM", "Нагрузка: %s ен на об/мин");
        j("time", "Time: %s s", "Время: %s с");
        j("overspeed_short", "Too fast: shatters!", "Перекрутка: раскол!");
        j("overspeed_reject_short", "Too fast: waits", "Перекрутка: ждёт");
        j("overspeed_destroy", "Above the window the ball shatters into scrap", "Выше окна шар раскалывается в брак");
        j("overspeed_reject", "Above the window the ball is not taken", "Выше окна шар не берётся");
        j("below", "Below the window the Calibrator waits", "Ниже окна Калибратор ждёт");
        j("bar", "%s RPM", "%s об/мин");
        j("lever.die", "Lever 1: Precision Calibration Die in the Calibrator", "Рычаг 1: прецизионная оснастка в Калибраторе");
        j("lever.enamel", "Lever 2: Boiled Enamel in the tank, %s mB per ball", "Рычаг 2: варёная эмаль в баке, %s мВ на шар");
        j("lever.exact", "Lever 3: exact window %s–%s RPM (Rotation Speed Controller)",
                "Рычаг 3: точное окно %s–%s об/мин (регулятор скорости вращения)");

        // JEI info pages
        FmLang.both(INFO_CALIBRATOR,
                "Kinetic block. Shaft from the back or from below. Balls go in from the top (funnel, chute, arm, by hand), "
                        + "balls and scrap come out on any side. Each recipe has an RPM window: below it the Calibrator waits, "
                        + "above it modern balls wait and ancient balls shatter. Fast windows put the block into heavy stress mode.",
                "Кинетический блок. Вал сзади или снизу. Шары подаются сверху (шлюз, жёлоб, рука, вручную), шары и брак "
                        + "забираются с любой стороны. У каждого рецепта своё окно оборотов: ниже окна Калибратор ждёт, выше "
                        + "современный шар ждёт, а древний раскалывается. На быстрых окнах блок переходит в тяжёлый режим нагрузки.");
        FmLang.both(INFO_DIE,
                "Right-click a Ball Calibrator to install it; sneak-right-click with an empty hand to take it back. "
                        + "Lever 1 of 3: lowers scrap and raises the yield. Automation cannot pull it out.",
                "ПКМ по Калибратору шаров — установить, ПКМ пустой рукой с Shift — снять. Рычаг 1 из 3: снижает брак и "
                        + "повышает выход. Автоматика её не вытаскивает.");
        FmLang.both(INFO_ENAMEL,
                "Fill the Ball Calibrator's tank (1000 mB) with pipes from any side except the shaft, or with a bucket. "
                        + "Lever 2 of 3: the Calibrator spends some per ball and lowers scrap.",
                "Заливается в бак Калибратора шаров (1000 мВ) трубой с любой стороны, кроме вала, или ведром. Рычаг 2 из 3: "
                        + "Калибратор тратит немного на каждый шар и даёт меньше брака.");
        FmLang.both(INFO_SCRAP_LOOP,
                "Scrap of the Ball Calibrator. It comes out together with the balls: sort it with a Brass Funnel filtered to "
                        + "deformed casings and send it to Crushing Wheels to win back metal and apricorn crumb.",
                "Брак Калибратора шаров. Выходит вместе с шарами: отделяйте его латунным шлюзом с фильтром по "
                        + "деформированным корпусам и отправляйте в дробильные колёса, чтобы вернуть металл и крошку априкорна.");
        FmLang.both(INFO_WET_LID,
                "Fire a wet lid with apricorn sap on a campfire or a soul campfire, or in the air flow of an Encased Fan "
                        + "behind lava, fire or a campfire. Furnaces, blast furnaces and smokers do not take wet lids. A blank "
                        + "lid gives a coloured lid, a wooden lid gives a coated lid for ancient balls. Lids with hydrophobic or "
                        + "luminescent enamel are not fired: send them to washing or haunting, a fan with lava burns them.",
                "Сырую крышку с априсоком обжигают на костре или костре душ либо в потоке вентилятора за лавой, огнём или "
                        + "костром. Печь, плавильная печь и коптильня сырые крышки не берут. Из пустой крышки выходит цветная, "
                        + "из деревянной — древняя крышка того же цвета. Крышки с гидрофобной или люминесцентной эмалью "
                        + "не обжигают: их отправляют на промывку или в огонь душ, вентилятор с лавой их сжигает.");

        FmLang.both(INFO_WIND,
                "Careful with windmills: with Living Wind their speed follows the weather. A gust can drive a geared "
                        + "windmill above 64 RPM, and an ancient ball above its window shatters. Run ancient balls through a "
                        + "Rotation Speed Controller or from water wheels.",
                "Осторожно с ветряком: с LivingWind его скорость меняется вместе с погодой. Порыв может разогнать ветряк "
                        + "через шестерни выше 64 об/мин, а древний шар выше своего окна раскалывается. Древние шары "
                        + "калибруйте через регулятор скорости вращения или от водяных колёс.");
        FmLang.both(INFO_COPPER_LINE,
                "Copper workshop, before brass and the Nether, no Deployer: a Stamp Press stamps a copper ingot into a stamped "
                        + "copper blank, a Mechanical Saw cuts the blank into a copper ball base. An unheated Mixer joins the base, "
                        + "a block of copper and a shaft into an unsoldered core; on a belt Spouts solder it with 50 mB "
                        + "of lava and quench it with 250 mB of water, a Press finishes the mechanism. Modern copper balls: a Press "
                        + "over a Basin with the mechanism and two lids; Great and Park balls: a Spout of sap. Patina Solution comes "
                        + "later, in the copper ancient ball mechanism.",
                "Медный цех — до латуни и Незера, без автономных активаторов: штамп-пресс штампует медный слиток в штампованную медную "
                        + "заготовку, механическая пила режет её в медную основу шара. Смешиватель без нагрева собирает основу, "
                        + "блок меди и вал в неспаянное ядро; на конвейере дозаторы паяют его 50 мВ лавы и "
                        + "закаляют 250 мВ воды, пресс доводит механизм. Современные медные шары — пресс над чашей с механизмом "
                        + "и двумя крышками; Грейтбол и Паркбол — дозатором с соком. Раствор патины нужен позже, для медного "
                        + "древнего механизма.");
        FmLang.both(INFO_STAMP_PRESS,
                "A Mechanical Press with the ball stamp in its head: craft a press with a Ball Stamp, or right-click a placed "
                        + "Mechanical Press with the stamp (it keeps its facing). Works like a press over a belt, a Depot or items "
                        + "on the ground, but only stamps: copper ingots, iron, overcharged gold (brass without New Age) and "
                        + "sturdy sheets into stamped blanks. It never presses in a Basin.",
                "Механический пресс со штампом шара в головке: скрафтите пресс со штампом или ПКМ штампом по стоящему "
                        + "механическому прессу (направление сохранится). Работает как пресс над конвейером, депо или предметами "
                        + "на земле, но только штампует: медные слитки, железные, заряженные золотые (без New Age — латунные) и "
                        + "прочные листы в штампованные заготовки. В чаше не работает.");
        FmLang.both(key("jei.stamping.title"), "Stamping", "Штамповка");
        FmLang.both(INFO_BAKED_APRICORN,
                "An apricorn left in a Smoker or on a campfire. Edible, if you must: little food and a chance of hunger.",
                "Априкорн, забытый в коптильне или на костре. Съедобно, если очень надо: сытости мало, может прихватить голод.");

        FmLang.both(INFO_CARAMEL,
                "Cooking mode «Create Basin and Mixer»: the base of Exp. Candies, Rare Candy, stat candies, sweets and the "
                        + "Whipped Dream. Made in a heated Mixer from apricorn sap, honey and an apricorn crumb. Exp. Candies "
                        + "grow in a heated Compactor (6 XS, 3 S, 3 M); an XL is assembled on a belt from three L candies; "
                        + "a Rare Candy is one XL with caramel and gilded enamel over a superheated Blaze Burner.",
                "Режим варки «Чаша и смешиватель Create»: основа конфет опыта, Редкой конфеты, конфет характеристик, "
                        + "сладостей и Взбитой мечты. Варится в смешивателе над горелкой из априсока, мёда и крошки "
                        + "априкорна. Конфеты опыта растут в уплотнителе над горелкой (6 XS, 3 S, 3 M); XL собирают на "
                        + "конвейере из трёх L; Редкая конфета — одна XL с карамелью и позолоченной эмалью над перегретой "
                        + "горелкой.");
        FmLang.both(TOOLTIP_POT_OFF,
                "Switched off by Create: Cobbleworks: cooking is done by Create's Mixer and Compactor and the Apothecary Vat",
                "Отключён настройкой Create: Cobbleworks: варят смешиватель и уплотнитель Create и Аптечный чан");
        FmLang.both(TOOLTIP_BALL_LINES,
                "Made on Create production lines, not at the crafting table. See the recipes in JEI or EMI.",
                "Делается на линиях Create, а не на верстаке. Рецепты смотрите в JEI или EMI.");

        // 1.1.0 (PLAN_110 18): the path of a new player, data/factoriomon/advancement/balls
        FmLang.both(key("advancement.balls.root"), "Ball Works", "Завод покеболов");
        FmLang.both(key("advancement.balls.root.description"), "Pick an apricorn. It becomes both the lid of a ball and the paint on it",
                "Сорвите априкорн. Из него выйдет и крышка шара, и краска для неё");
        FmLang.both(key("advancement.balls.washed_apricorn"), "Nothing Goes to Waste", "Безотходное производство");
        FmLang.both(key("advancement.balls.washed_apricorn.description"), "Mix an apricorn with water. The sap is your paint, the Washed Apricorn will be the lid",
                "Смешайте априкорн с водой в смешивателе. Сок станет краской, а мытый априкорн — крышкой");
        FmLang.both(key("advancement.balls.blank_lid"), "Half the Job", "Полдела");
        FmLang.both(key("advancement.balls.blank_lid.description"), "Saw a Washed Apricorn into Blank Ball Lids",
                "Распилите мытый априкорн механической пилой на пустые крышки");
        FmLang.both(key("advancement.balls.wet_lid"), "Wet Paint", "Осторожно, окрашено");
        FmLang.both(key("advancement.balls.wet_lid.description"), "Coat a blank lid with apricorn sap under a Spout",
                "Покройте пустую крышку априсоком под дозатором");
        FmLang.both(key("advancement.balls.lid"), "Trial by Fire", "Боевое крещение");
        FmLang.both(key("advancement.balls.lid.description"), "Fire a wet lid on a campfire or in the hot air of an Encased Fan. A Poké Ball needs a red lid and a white one",
                "Обожгите сырую крышку на костре или в горячем потоке вентилятора. Покеболу нужны красная и белая");
        FmLang.both(key("advancement.balls.stamp_press"), "A Good Impression", "Хорошее впечатление");
        FmLang.both(key("advancement.balls.stamp_press.description"), "Fit a Mechanical Press with a Ball Stamp to get a Stamp Press",
                "Вставьте штамп основы шара в механический пресс — получится штамп-пресс");
        FmLang.both(key("advancement.balls.copper_base"), "Stamped and Sawn", "Штамп и пила");
        FmLang.both(key("advancement.balls.copper_base.description"), "Stamp a copper ingot, then saw the blank into a Copper Ball Base",
                "Отштампуйте медный слиток и распилите заготовку в медную основу шара");
        FmLang.both(key("advancement.balls.copper_core"), "Heart of Copper", "Медное сердце");
        FmLang.both(key("advancement.balls.copper_core.description"), "Mix the base with a block of copper and a shaft",
                "Смешайте основу с блоком меди и валом");
        FmLang.both(key("advancement.balls.copper_mechanism"), "Click!", "Щёлк!");
        FmLang.both(key("advancement.balls.copper_mechanism.description"), "Solder the core with lava, quench it with water and press it, all on one belt",
                "Спаяйте ядро лавой, остудите водой и прижмите прессом — всё на одном конвейере");
        FmLang.both(key("advancement.balls.uncalibrated"), "Almost a Ball", "Почти шар");
        FmLang.both(key("advancement.balls.uncalibrated.description"), "Press a copper mechanism and two coloured lids together over a Basin",
                "Соедините медный механизм и две цветные крышки прессом над чашей");
        FmLang.both(key("advancement.balls.calibrator"), "Fine Tuning", "Тонкая настройка");
        FmLang.both(key("advancement.balls.calibrator.description"), "Get a Ball Calibrator and bring a shaft to its back or from below",
                "Получите Калибратор шаров и подведите к нему вал сзади или снизу");
        FmLang.both(key("advancement.balls.first_ball"), "The First of Many", "Первый из многих");
        FmLang.both(key("advancement.balls.first_ball.description"), "Calibrate a ball. Its speed window is in JEI and in the Engineer's Goggles",
                "Откалибруйте шар. Нужные обороты показывают JEI и инженерные очки");
        FmLang.both(key("advancement.balls.precision_die"), "No Room for Error", "Без права на ошибку");
        FmLang.both(key("advancement.balls.precision_die.description"), "Make a Precision Calibration Die and click a Calibrator with it: less scrap, more balls",
                "Сделайте прецизионную оснастку и вставьте её в Калибратор: меньше брака, больше шаров");
        FmLang.both(key("advancement.balls.ancient_ball"), "The Old Ways", "По старинке");
        FmLang.both(key("advancement.balls.ancient_ball.description"), "Calibrate an ancient ball. Mind the speed: too fast and it shatters",
                "Откалибруйте древний шар. Не разгоняйтесь: от лишних оборотов он расколется");
        FmLang.both(key("advancement.balls.iron_mechanism"), "Iron Discipline", "Железная дисциплина");
        FmLang.both(key("advancement.balls.iron_mechanism.description"), "Move on to iron: assemble an Iron Ball Mechanism",
                "Перейдите на железо: соберите железный механизм шара");
        FmLang.both(key("advancement.balls.overcharged_mechanism"), "High Voltage", "Высокое напряжение");
        FmLang.both(key("advancement.balls.overcharged_mechanism.description"), "Assemble an Overcharged Ball Mechanism",
                "Соберите заряженный механизм шара");
        FmLang.both(key("advancement.balls.master_ball"), "Production Never Fails", "Производство без промаха");
        FmLang.both(key("advancement.balls.master_ball.description"), "Calibrate a Master Ball",
                "Откалибруйте мастербол");

        // 1.1.0: "Next: …" on parts (client/StepHints)
        FmLang.both(key("hint"), "Next: %s", "Дальше: %s");
        FmLang.both(key("hint.washed_apricorn"), "saw it into blank lids", "распилить на пустые крышки");
        FmLang.both(key("hint.blank_lid"), "coat it with apricorn sap under a Spout", "покрыть априсоком под дозатором");
        FmLang.both(key("hint.wet_lid"), "see its recipes in JEI: most coats are fired on a campfire or in hot fan air", "обжечь на костре или в горячем потоке вентилятора; для особых покрытий смотрите JEI");
        FmLang.both(key("hint.lid"), "join two with a copper mechanism in a Basin under a Press, or put them on better mechanisms with a Deployer", "соединить две с медным механизмом в чаше под прессом или ставить на механизмы получше автономным активатором");
        FmLang.both(key("hint.wooden_lid"), "coat it with apricorn sap, or put it on an ancient mechanism with a Deployer", "покрыть априсоком или поставить на древний механизм автономным активатором");
        FmLang.both(key("hint.coated_lid"), "put it on an ancient mechanism with a Deployer", "поставить на древний механизм автономным активатором");
        FmLang.both(key("hint.special_lid"), "put it on a mechanism with a Deployer", "поставить на механизм автономным активатором");
        FmLang.both(key("hint.copper_blank"), "saw it into a ball base", "распилить в основу шара");
        FmLang.both(key("hint.blank"), "press it into a ball base", "прижать прессом в основу шара");
        FmLang.both(key("hint.copper_base"), "mix it with a block of copper and a shaft", "смешать с блоком меди и валом");
        FmLang.both(key("hint.base"), "assemble a mechanism from it on a belt", "собрать из неё механизм на конвейере");
        FmLang.both(key("hint.copper_core"), "on a belt: lava, then water from Spouts, then a Press", "на конвейере: лава и вода из дозаторов, затем пресс");
        FmLang.both(key("hint.charged_raidite"), "make cheers from it on a belt or Wishing Pieces in Mechanical Crafters", "собрать из него крики на конвейере или осколки желаний в механических сборщиках");
        FmLang.both(key("hint.copper_mechanism"), "press it with two coloured lids over a Basin", "соединить с двумя цветными крышками прессом над чашей");
        FmLang.both(key("hint.mechanism"), "assemble a ball from it on a belt", "собрать из него шар на конвейере");
        FmLang.both(key("hint.ancient_mechanism"), "assemble an ancient ball from it on a belt", "собрать из него древний шар на конвейере");
        FmLang.both(key("hint.uncalibrated"), "put it into a Ball Calibrator", "положить в Калибратор шаров");
        FmLang.both(key("hint.ball_stamp"), "right-click a Mechanical Press with it", "нажать ПКМ по механическому прессу");
        FmLang.both(key("hint.die"), "right-click a Ball Calibrator with it", "нажать ПКМ по Калибратору шаров");
        FmLang.both(key("hint.scrap"), "crush it to get most of the metal back", "раздробить: вернётся большая часть металла");
        FmLang.both(key("hint.ancient_scrap"), "crush or mill it to get materials back", "раздробить или перемолоть: вернётся часть сырья");
        FmLang.both(TOOLTIP_STARTER_BALL,
                "The crafting table makes one at a time. A Create production line gets far more out of each apricorn: see JEI or EMI.",
                "На верстаке выходит по одному. Линия Create получает с априкорна намного больше: смотрите JEI или EMI.");

        // 0.9.0 (PLAN_090 6.2): goggles of the Stamp Press
        sp("title", "Stamp Press:", "Штамп-пресс:");
        sp("speed", "Speed: %1$s rpm", "Скорость: %1$s об/мин");
        sp("recipe", "Stamps: %1$s", "Штампует: %1$s");
        sp("no_recipe", "No stamping recipe for %1$s", "Нет рецепта штамповки для %1$s");
        sp("progress", "Stroke: %1$s %%", "Ход: %1$s %%");
        sp("idle", "Waiting", "Ожидание");
        sp("hint.no_basin", "Works on a belt or a depot, not over a basin", "Работает над конвейером или депо, не над чашей");

        // 1.1.0 (PLAN_110): the Poké Dynamo
        FmLang.both(key("goggles.workers.title.turning"), "Poké Dynamo:", "Поке-динамо:");
        FmLang.both(key("goggles.workers.title.running"), "Poké Treadmill:", "Поке-дорожка:");
        FmLang.both(key("goggles.workers.no_pasture.running"), "Put its open end against a Pasture", "Поставьте открытым концом к пастбищу");
        FmLang.both(key("goggles.workers.nobody.running"), "No free Pokémon in the Pasture that walks and fits", "В пастбище нет свободного покемона, который ходит по земле и помещается");
        FmLang.both(key("display.workers.running"), "%1$s SU, workers: %2$s", "%1$s ен, рабочих: %2$s");
        FmLang.both(key("goggles.workers.no_pasture"), "Place it against a Pasture", "Поставьте вплотную к пастбищу");
        FmLang.both(key("goggles.workers.nobody.turning"), "No free Fighting, Ground, Rock or Steel Pokémon in the Pasture", "В пастбище нет свободных боевых, земляных, каменных или стальных покемонов");
        FmLang.both(key("goggles.workers.powered"), "Stopped by redstone", "Остановлено редстоуном");
        FmLang.both(key("goggles.workers.disabled"), "Switched off in the config", "Отключено в настройках");
        FmLang.both(key("goggles.workers.fed"), "Fed, berries left: %1$s", "Сыты, ягод в запасе: %1$s");
        FmLang.both(key("goggles.workers.hungry"), "Hungry: %1$s %% of the power. Add berries", "Голодны: %1$s %% силы. Добавьте ягод");
        FmLang.both(key("goggles.workers.teamwork"), "Teamwork, one species: +%1$s %%", "Слаженная бригада одного вида: +%1$s %%");
        FmLang.both(key("display.workers.turning"), "%1$s SU, workers: %2$s", "%1$s ен, рабочих: %2$s");
        FmLang.both(key("display.workers.heating"), "Heat power %1$s, workers: %2$s", "Сила нагрева %1$s, рабочих: %2$s");
        FmLang.both(key("goggles.workers.title.heating"), "Poké Hearth:", "Поке-очаг:");
        FmLang.both(key("goggles.workers.nobody.heating"), "No free Fire Pokémon in the Pasture", "В пастбище нет свободных огненных покемонов");
        FmLang.both(key("goggles.workers.worker_power"), "%1$s, Lv. %2$s: power %3$s", "%1$s, ур. %2$s: сила %3$s");
        FmLang.both(key("goggles.workers.likes"), "Favourite taste: %1$s", "Любимый вкус: %1$s");
        FmLang.both(key("display.workers.watering"), "Water power %1$s, workers: %2$s", "Напор %1$s, рабочих: %2$s");
        FmLang.both(key("display.workers.freezing"), "Frost power %1$s, workers: %2$s", "Сила мороза %1$s, рабочих: %2$s");
        FmLang.both(key("goggles.workers.title.watering"), "Poké Spring:", "Поке-родник:");
        FmLang.both(key("goggles.workers.title.freezing"), "Poké Freezer:", "Поке-морозильник:");
        FmLang.both(key("goggles.workers.nobody.watering"), "No free Water Pokémon in the Pasture", "В пастбище нет свободных водных покемонов");
        FmLang.both(key("goggles.workers.nobody.freezing"), "No free Ice Pokémon in the Pasture", "В пастбище нет свободных ледяных покемонов");
        FmLang.both(key("goggles.workers.title.charging"), "Poké Generator:", "Поке-генератор:");
        FmLang.both(key("goggles.workers.nobody.charging"), "No free Electric Pokémon in the Pasture", "В пастбище нет свободных электрических покемонов");
        FmLang.both(key("goggles.workers.energy"), "Energy: %1$s / %2$s FE", "Энергия: %1$s / %2$s FE");
        FmLang.both(key("goggles.workers.energy_rate"), "Makes %1$s FE per tick", "Даёт %1$s FE в тик");
        FmLang.both(key("goggles.workers.charging"), "Charging: %1$s, %2$s%%", "Заряжает: %1$s, %2$s%%");
        FmLang.both(key("display.workers.charging"), "Electric power %1$s, workers: %2$s", "Сила тока %1$s, рабочих: %2$s");
        FmLang.both(key("goggles.workers.water"), "Water: %1$s / %2$s mB", "Вода: %1$s / %2$s мВ");
        FmLang.both(key("goggles.workers.water_rate"), "Makes %1$s mB per tick", "Даёт %1$s мВ в тик");
        FmLang.both(key("goggles.workers.ice"), "Ice ready: %1$s", "Готового льда: %1$s");
        FmLang.both(key("goggles.workers.ice_rate"), "One ice in %1$s s, 1000 mB each", "Один лёд за %1$s с, по 1000 мВ");
        FmLang.both("config.jade.plugin_factoriomon", "Create: Cobbleworks", "Create: Cobbleworks");
        FmLang.both("config.jade.plugin_factoriomon.machines", "Machine status without goggles", "Состояние машин без очков");
        FmLang.both(key("goggles.workers.heat.passive"), "Embers: heats passively", "Тлеет: пассивный нагрев");
        FmLang.both(key("goggles.workers.heat.heated"), "Heats like a lit Blaze Burner", "Греет как горящая горелка");
        FmLang.both(key("goggles.workers.heat.superheated"), "Heats like a seething Blaze Burner", "Греет как раскалённая горелка");
        FmLang.both(key("goggles.workers.heat.next"), "Power %1$s, next level from %2$s", "Сила %1$s, следующая ступень с %2$s");
        FmLang.both(key("goggles.workers.burner"), "A Blaze Burner is set in", "Горелка всполоха вставлена");
        FmLang.both(key("goggles.workers.superheat_appetite"), "Superheating takes %1$s times the berries", "На перегрев ягод уходит в %1$s раза больше");
        FmLang.both(key("goggles.workers.needs_burner"), "Set a Blaze Burner in to superheat", "Для перегрева вставьте горелку всполоха");
        FmLang.both(key("goggles.workers.needs_burner.boiler"), "Without it a boiler gets only passive heat", "Без неё котлу достаётся лишь пассивный нагрев");
        FmLang.both(key("advancement.workers.root"), "Pokémon on the Payroll", "Покемоны на зарплате");
        FmLang.both(key("advancement.workers.root.description"), "Make a Poké Dynamo or a Poké Treadmill and place it against a Pasture with your Pokémon", "Сделайте Поке-динамо или Поке-дорожку и поставьте вплотную к пастбищу с вашими покемонами");
        FmLang.both(key("advancement.workers.full_crew"), "Four in Harness", "Четверо в упряжке");
        FmLang.both(key("advancement.workers.full_crew.description"), "Give one of your blocks a full crew of Pokémon", "Соберите у своего блока полную бригаду покемонов");
        FmLang.both(key("advancement.workers.teamwork"), "One of a Kind", "Одного поля ягоды");
        FmLang.both(key("advancement.workers.teamwork.description"), "Give a block a full crew of one species", "Соберите полную бригаду из одного вида");
        FmLang.both(key("advancement.workers.favourite"), "Employee Benefits", "Соцпакет");
        FmLang.both(key("advancement.workers.favourite.description"), "Feed a crew a berry that somebody in it loves by nature", "Дайте бригаде ягоду, которую кто-то в ней любит по характеру");
        FmLang.both(key("advancement.workers.hot_shift"), "Hot Shift", "Горячая смена");
        FmLang.both(key("advancement.workers.hot_shift.description"), "Superheat a Poké Hearth with a Blaze Burner set into it", "Вставьте в Поке-очаг горелку всполоха и раскалите его до предела");
        FmLang.both(key("advancement.workers.first_ice"), "Cold Shift", "Холодная смена");
        FmLang.both(key("advancement.workers.first_ice.description"), "Let Ice Pokémon make the first block of ice in your Poké Freezer", "Пусть ледяные покемоны сделают первый лёд в вашем Поке-морозильнике");
        FmLang.both(key("advancement.workers.live_wire"), "Live Wire", "Под напряжением");
        FmLang.both(key("advancement.workers.live_wire.description"), "Power a machine with the energy of Electric Pokémon from your Poké Generator", "Запитайте машину энергией электрических покемонов из вашего Поке-генератора");
        FmLang.both(key("advancement.workers.conductor"), "All Aboard!", "По вагонам!");
        FmLang.both(key("advancement.workers.conductor.description"), "Give a Train Schedule to a wild Pokémon that sits in front of the Train Controls", "Вручите расписание поезда дикому покемону, который сидит перед контроллером поезда");
        FmLang.both(key("hint.train_owned"), "%1$s will go back into its Poké Ball. Only a wild Pokémon stays on a train", "%1$s вернётся в свой шар. В поезде остаётся только дикий покемон");
        FmLang.both(key("advancement.workers.full_steam"), "Full Steam Ahead", "На всех парах");
        FmLang.both(key("advancement.workers.full_steam.description"), "Run a steam engine on the heat of a Poké Hearth, with a Poké Spring working at the same Pasture",
                "Запустите паровой двигатель на тепле Поке-очага, пока у того же пастбища работает Поке-родник");
        FmLang.both(key("ponder.tag.cobbleworks"), "Create: Cobbleworks", "Create: Cobbleworks");
        FmLang.both(key("ponder.tag.cobbleworks.description"), "Poké Ball production, Pokémon at work, and Create together with the blocks of Cobblemon",
                "Производство покеболов, работа для покемонов и блоки Cobblemon вместе с Create");
        // After 1.3.0: what a machine is for, under Shift in the inventory, as at the blocks of Create
        FmLang.both("block.factoriomon.poke_dynamo.tooltip.summary", "Lets your Pokémon _turn a shaft_ and power Create's machines.",
                "Ваши покемоны _крутят вал_ и приводят в движение машины Create.");
        FmLang.both("block.factoriomon.poke_dynamo.tooltip.condition1", "When next to a Pasture", "Рядом с пастбищем");
        FmLang.both("block.factoriomon.poke_dynamo.tooltip.behaviour1", "Up to four _Fighting_, _Ground_, _Rock_ or _Steel_ Pokémon from it go to work.",
                "До четырёх _боевых_, _земляных_, _каменных_ или _стальных_ покемонов оттуда берутся за работу.");
        FmLang.both("block.factoriomon.poke_dynamo.tooltip.condition2", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_dynamo.tooltip.behaviour2", "The crew works at _full strength_. Without berries it works at _half_.",
                "Бригада работает _в полную силу_. Без ягод она работает _вполсилы_.");
        FmLang.both("block.factoriomon.poke_treadmill.tooltip.summary", "A running Pokémon _turns a shaft_. _Any type_ can do it.",
                "Покемон бежит по ленте и _крутит вал_. Подойдёт _любой тип_.");
        FmLang.both("block.factoriomon.poke_treadmill.tooltip.condition1", "When its open end faces a Pasture", "Если открытый конец смотрит на пастбище");
        FmLang.both("block.factoriomon.poke_treadmill.tooltip.behaviour1", "One Pokémon from it runs on the belt. It has to _walk on land_ and _fit on the belt_; a _faster_ one gives more power.",
                "Один покемон оттуда бежит по ленте. Он должен _ходить по земле_ и _помещаться на ленте_; чем он _быстрее_, тем больше силы.");
        FmLang.both("block.factoriomon.poke_treadmill.tooltip.condition2", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_treadmill.tooltip.behaviour2", "The runner works at _full strength_. Without berries it only _walks_, at half strength.",
                "Бегун работает _в полную силу_. Без ягод он идёт _шагом_ и работает вполсилы.");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.summary", "Fire Pokémon _heat_ what stands on it: a _Basin_, an _Apothecary Vat_ or a _steam engine boiler_.",
                "Огненные покемоны _греют_ то, что стоит сверху: _чашу_, _Аптечный чан_ или _котёл парового двигателя_.");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.condition1", "When next to a Pasture", "Рядом с пастбищем");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.behaviour1", "Up to four _Fire_ Pokémon from it go to work.",
                "До четырёх _огненных_ покемонов оттуда берутся за работу.");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.condition2", "When R-Clicked with a Blaze Burner", "При ПКМ горелкой всполоха");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.behaviour2", "The burner is _set into_ the hearth. Boilers then get _full heat_, and a strong crew can _superheat_.",
                "Горелка _вставляется_ в очаг. Котёл получает _полный жар_, а сильная бригада может дать _перегрев_.");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.condition3", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_hearth.tooltip.behaviour3", "The crew works at _full strength_. Without berries it works at _half_.",
                "Бригада работает _в полную силу_. Без ягод она работает _вполсилы_.");
        FmLang.both("block.factoriomon.poke_spring.tooltip.summary", "Water Pokémon fill its tank with _water_.",
                "Водные покемоны наполняют его бак _водой_.");
        FmLang.both("block.factoriomon.poke_spring.tooltip.condition1", "When next to a Pasture", "Рядом с пастбищем");
        FmLang.both("block.factoriomon.poke_spring.tooltip.behaviour1", "Up to four _Water_ Pokémon from it go to work.",
                "До четырёх _водных_ покемонов оттуда берутся за работу.");
        FmLang.both("block.factoriomon.poke_spring.tooltip.condition2", "When a tank stands on it", "Если сверху стоит бак");
        FmLang.both("block.factoriomon.poke_spring.tooltip.behaviour2", "The water goes up _by itself_. Pipes and buckets take it from _any side_.",
                "Вода поднимается _сама_. Трубы и вёдра берут её _с любой стороны_.");
        FmLang.both("block.factoriomon.poke_spring.tooltip.condition3", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_spring.tooltip.behaviour3", "The crew works at _full strength_. Without berries it works at _half_.",
                "Бригада работает _в полную силу_. Без ягод она работает _вполсилы_.");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.summary", "Ice Pokémon turn _water_ into _ice_.",
                "Ледяные покемоны превращают _воду_ в _лёд_.");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.condition1", "When next to a Pasture", "Рядом с пастбищем");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.behaviour1", "Up to four _Ice_ Pokémon from it go to work, if there is _water_ in the tank.",
                "До четырёх _ледяных_ покемонов оттуда берутся за работу, если в баке есть _вода_.");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.condition2", "When R-Clicked with an empty hand", "При ПКМ пустой рукой");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.behaviour2", "Gives you the _ice_. A Funnel takes it too.",
                "Отдаёт _лёд_. Его забирает и шлюз.");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.condition3", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_freezer.tooltip.behaviour3", "The crew works at _full strength_. Without berries it works at _half_.",
                "Бригада работает _в полную силу_. Без ягод она работает _вполсилы_.");
        FmLang.both("block.factoriomon.poke_generator.tooltip.summary", "Electric Pokémon make _energy_ (FE) for machines that run on it.",
                "Электрические покемоны вырабатывают _энергию_ (FE) для машин, которые на ней работают.");
        FmLang.both("block.factoriomon.poke_generator.tooltip.condition1", "When next to a Pasture", "Рядом с пастбищем");
        FmLang.both("block.factoriomon.poke_generator.tooltip.behaviour1", "Up to four _Electric_ Pokémon from it go to work.",
                "До четырёх _электрических_ покемонов оттуда берутся за работу.");
        FmLang.both("block.factoriomon.poke_generator.tooltip.condition2", "When a machine touches it", "Если машина стоит вплотную");
        FmLang.both("block.factoriomon.poke_generator.tooltip.behaviour2", "It gets the energy _without wires_.",
                "Она получает энергию _без проводов_.");
        FmLang.both("block.factoriomon.poke_generator.tooltip.condition3", "When given Berries", "Если дать ягоды");
        FmLang.both("block.factoriomon.poke_generator.tooltip.behaviour3", "The crew works at _full strength_. Without berries it works at _half_.",
                "Бригада работает _в полную силу_. Без ягод она работает _вполсилы_.");
        FmLang.both("block.factoriomon.ball_calibrator.tooltip.summary", "The last step of every _Poké Ball_ line: turns an _uncalibrated ball_ into finished balls.",
                "Последний шаг любой линии _покеболов_: превращает _неоткалиброванный шар_ в готовые.");
        FmLang.both("block.factoriomon.ball_calibrator.tooltip.condition1", "When the speed is right", "При правильных оборотах");
        FmLang.both("block.factoriomon.ball_calibrator.tooltip.behaviour1", "You get _finished balls_. Goggles and JEI show the speed each ball needs.",
                "Получаются _готовые шары_. Нужные обороты показывают инженерные очки и JEI.");
        FmLang.both("block.factoriomon.ball_calibrator.tooltip.condition2", "When the speed is wrong", "При неправильных оборотах");
        FmLang.both("block.factoriomon.ball_calibrator.tooltip.behaviour2", "Balls can turn into _scrap_, which you can recycle.",
                "Шары могут стать _браком_. Его можно переработать.");
        FmLang.both("block.factoriomon.stamp_press.tooltip.summary", "Stamps _ball blanks_ out of metal.",
                "Штампует из металла _заготовки шаров_.");
        FmLang.both("block.factoriomon.stamp_press.tooltip.condition1", "When placed above a Belt or Depot", "Над конвейером или депо");
        FmLang.both("block.factoriomon.stamp_press.tooltip.behaviour1", "Stamps the items below it. It does _not_ work over a Basin.",
                "Штампует предметы под собой. Над чашей _не_ работает.");
        FmLang.both("block.factoriomon.apothecary_vat.tooltip.summary", "Brews strong _medicine_ from ingredients and _water_.",
                "Варит сильные _лекарства_ из ингредиентов и _воды_.");
        FmLang.both("block.factoriomon.apothecary_vat.tooltip.condition1", "When driven from the top", "Если подвести вал сверху");
        FmLang.both("block.factoriomon.apothecary_vat.tooltip.behaviour1", "Brews, as long as it has _energy_ (FE) or _heat_ from below.",
                "Варит, пока есть _энергия_ (FE) или _тепло_ снизу.");
        FmLang.both("block.factoriomon.apothecary_vat.tooltip.condition2", "When it gets more energy", "Чем больше энергии");
        FmLang.both("block.factoriomon.apothecary_vat.tooltip.behaviour2", "Works _faster_ and can brew _harder recipes_.",
                "Тем _быстрее_ варит и тем _сложнее рецепты_ ему доступны.");
        FmLang.both(INFO_POKE_SPRING,
                "Place it against a Pasture: up to four Water Pokémon fill its tank. A crew of about level 50 gives about 40 mB per tick. It "
                        + "hands the water to a tank standing on it; pipes and buckets take it from any side. Berries work as in the Poké Dynamo.",
                "Поставьте вплотную к пастбищу: до четырёх водных покемонов наполняют его бак. Бригада примерно 50 уровня даёт около 40 мВ в "
                        + "тик. Баку, стоящему сверху, он отдаёт воду сам, трубы и вёдра берут её с любой стороны. Ягоды работают как у Поке-динамо.");
        FmLang.both(INFO_POKE_GENERATOR,
                "Place it against a Pasture: up to four Electric Pokémon make energy (FE), a crew of about level 50 about 40 FE per tick. It hands "
                        + "the energy to every machine and connector that touches it: a Restoration Tank works faster with it, and so do machines of "
                        + "Create: New Age and other mods that run on FE. A Pokémon Radar on a Depot that touches it charges too. Berries work as in the Poké Dynamo.",
                "Поставьте вплотную к пастбищу: до четырёх электрических покемонов вырабатывают энергию (FE), бригада примерно 50 уровня — около "
                        + "40 FE в тик. Он сам отдаёт её всем машинам и коннекторам, которые его касаются: восстанавливающий резервуар с ней работает "
                        + "быстрее, берут её и машины Create: New Age и других модов на FE. Радар покемонов на депо, которое касается генератора, тоже заряжается. Ягоды работают как у Поке-динамо.");
        FmLang.both(INFO_POKEMON_RADAR,
                "Right-click to open a 3D map of the land around you with the rare Pokémon on it. Click one of them, and a beam of light that only you "
                        + "see follows it. The map takes 20 FE per tick, a beam 25,000 FE. Charge the radar on a Depot that touches a Poké Generator, "
                        + "or under an Energiser of Create: New Age. It shows legendary, mythical, Ultra Beast, Paradox and shiny "
                        + "Pokémon. The Poké Ball in the corner of the map adds any other Pokémon by name. The spyglass on the left "
                        + "lists who of the rare kinds you choose can appear in the 3×3 chunks around you, for 500,000 FE.",
                "Правый клик открывает 3D-карту местности вокруг вас с редкими покемонами. Нажмите на одного из них, и за ним пойдёт луч света, "
                        + "который видите только вы. Карта тратит 20 FE в тик, луч — 25 000 FE. Заряжайте радар на депо, которое касается "
                        + "Поке-генератора, или под электризатором Create: New Age. Видны легендарные, мифические покемоны, "
                        + "ультрачудовища, парадоксы и шайни. Покебол в углу карты добавляет любого другого покемона по имени. Подзорная труба слева "
                        + "за 500 000 FE скажет, кто из выбранных вами редких может появиться в 3×3 чанках вокруг вас.");
        FmLang.both(INFO_POKE_FREEZER,
                "Place it against a Pasture and bring water: up to four Ice Pokémon turn every 1000 mB into a block of ice, a crew of about "
                        + "level 50 in about 5 seconds. Take the ice with an empty hand or a funnel. A Mixer makes obsidian from a block of it and 1000 mB of lava, or a Powder Snow Bucket from ice, a snow block and a bucket; a Millstone grinds it into snowballs. Berries work as in the Poké Dynamo.",
                "Поставьте вплотную к пастбищу и подведите воду: до четырёх ледяных покемонов превращают каждые 1000 мВ в блок льда, бригада "
                        + "примерно 50 уровня — около 5 секунд. Лёд забирайте пустой рукой или шлюзом. Миксер делает обсидиан из блока льда и 1000 мВ лавы или ведро рыхлого снега из льда, снежного блока и ведра; жёрнов мелет лёд в снежки. Ягоды работают как у Поке-динамо.");
        FmLang.both(INFO_POKE_HEARTH,
                "Place it against a Pasture and under a boiler, a Basin or the Apothecary Vat: up to four Fire Pokémon heat it. Level and "
                        + "base Special Attack decide the heat: a crew of about level 45 heats like a lit Blaze Burner, a weaker one only "
                        + "passively. Right-click it with a Blaze Burner to set it in: only then a boiler gets more than passive heat, and a crew "
                        + "of about level 90 superheats, for twice the berries. Berries work as in the Poké Dynamo; a hungry crew has half the power.",
                "Поставьте вплотную к пастбищу и под котёл, чашу или Аптечный чан: до четырёх огненных покемонов греют его. Уровень и "
                        + "базовая спец. атака решают силу: бригада примерно 45 уровня греет как горящая горелка всполоха, слабее — только "
                        + "пассивно. Вставьте горелку всполоха правым кликом: только с ней котёл получает больше пассивного нагрева, а бригада примерно "
                        + "90 уровня раскаляет очаг до предела, но ест вдвое больше ягод. Ягоды работают как у Поке-динамо; у голодной бригады половина силы.");
        FmLang.both(INFO_POKE_DYNAMO,
                "Place it against a Pasture: up to four Fighting, Ground, Rock or Steel Pokémon from it turn the shaft at 32 RPM. "
                        + "Level, type and base Attack decide how much stress they carry. Berries (by hand, funnel or Mechanical Arm) "
                        + "keep them at full strength, a hungry crew works at half. Four of one species get a "
                        + "teamwork bonus, a berry that suits their nature lasts longer. A redstone "
                        + "signal stops it; a comparator reads the berries.",
                "Поставьте вплотную к пастбищу: до четырёх боевых, земляных, каменных или стальных покемонов оттуда крутят вал на "
                        + "32 об/мин. Уровень, тип и базовая атака решают, какую нагрузку они потянут. Ягоды (рукой, шлюзом или "
                        + "механической рукой) держат их в полной силе, голодная бригада работает вполсилы. Четверо одного вида получают "
                        + "бонус слаженности, ягода по характеру кормит дольше. Сигнал редстоуна останавливает; компаратор показывает запас ягод.");
        FmLang.both(INFO_POKE_TREADMILL,
                "Two blocks long; put its open end against a Pasture. One Pokémon from it runs on the belt and turns the shaft at 32 RPM. "
                        + "Every type can, if it walks on the ground and is not too wide. Level and base Speed decide how much stress it carries. "
                        + "Berries keep it at full strength, a hungry one walks at half. Dynamos and the other blocks at the same Pasture "
                        + "choose their Pokémon first. A redstone signal stops it; a comparator reads the berries.",
                "Длиной в два блока; поставьте открытым концом к пастбищу. Один покемон оттуда бежит по ленте и крутит вал на 32 об/мин. "
                        + "Годится любой тип, если покемон ходит по земле и не слишком широк. Уровень и базовая скорость решают, какую нагрузку он "
                        + "потянет. Ягоды держат его в полной силе, голодный идёт шагом и работает вполсилы. Динамо и другие блоки у того же "
                        + "пастбища выбирают покемонов первыми. Сигнал редстоуна останавливает; компаратор показывает запас ягод.");
        FmLang.both(key("goggles.workers.worker"), "%1$s, Lv. %2$s: %3$s SU", "%1$s, ур. %2$s: %3$s ен");
        FmLang.both(key("goggles.workers.total"), "Total: %1$s SU", "Всего: %1$s ен");

        // 0.7.0: the Apothecary Vat (DESIGN.md 22)
        v("title", "Apothecary Vat:", "Аптечный чан:");
        v("status.idle", "Empty", "Пусто");
        v("status.settling", "Settling the mixture...", "Смесь оседает...");
        v("status.mixture", "No recipe: the contents must be one recipe, whole times", "Нет рецепта: внутри должен быть ровно один рецепт, целое число раз");
        v("status.no_water", "Not enough water", "Мало воды");
        v("status.output_full", "Output full", "Выход заполнен");
        v("status.too_slow", "Too slow: needs 32 RPM", "Слишком медленно: нужно 32 об/мин");
        v("status.no_power", "No power: a lit Blaze Burner below", "Нет питания: снизу нужна горящая горелка");
        v("status.no_power_energy", "No power: connect energy (Create: New Age)", "Нет питания: подключите электричество (Create: New Age)");
        v("status.warming", "Warming up: the power is below the recipe's tier", "Разгон: мощность ниже ступени рецепта");
        v("status.running", "Brewing", "Варит");
        v("recipe", "Brewing %1$s ×%2$s (batches: %3$s)", "Варится %1$s ×%2$s (партий: %3$s)");
        v("need_tier", "Needs tier %s", "Нужна ступень %s");
        v("time", "%s s per batch", "%s с на партию");
        v("source.energy", "Power: energy (FE)", "Питание: энергия (FE)");
        v("source.heat", "Power: Blaze Burner below", "Питание: горелка снизу");
        v("source.either", "Power: energy or Blaze Burner", "Питание: энергия или горелка");
        v("source.auto", "Power: automatic", "Питание: автоматически");
        v("tier", "Tier %1$s: speed ×%2$s, %3$s FE/t", "Ступень %1$s: скорость ×%2$s, %3$s FE/т");
        v("tier_heat", "Tier %1$s from the burner: speed ×%2$s", "Ступень %1$s от горелки: скорость ×%2$s");
        v("tier_none", "No power tier", "Ступени нет");
        v("buffer", "Buffer: %1$s / %2$s FE", "Буфер: %1$s / %2$s FE");
        v("intake", "Intake: %s FE/t on average", "Приток: в среднем %s FE/т");
        v("water", "Water: %1$s / %2$s mB", "Вода: %1$s / %2$s мВ");
        v("speed", "Rotation: %1$s RPM (×%2$s)", "Вращение: %1$s об/мин (×%2$s)");
        FmLang.both(key("jei.apothecary_brewing.title"), "Apothecary Vat", "Аптечный чан");
        FmLang.both(key("jei.apothecary_brewing.tier"), "Min. tier %s", "Мин. ступень %s");
        FmLang.both(key("jei.apothecary_brewing.time"), "%s s (×1)", "%s с (×1)");
        FmLang.both(key("jei.apothecary_brewing.seasoning"), "Seasoning: %s", "Приправа: %s");
        // 1.0.0: what each processor of Cobblemon's pot writes into the result (the names of the pot's own JSON)
        FmLang.both(key("vat.seasoning.spawn_bait"), "spawn bait", "приманка");
        FmLang.both(key("vat.seasoning.food_colour"), "colour", "цвет");
        FmLang.both(key("vat.seasoning.ingredient"), "ingredients", "ингредиенты");
        FmLang.both(key("vat.seasoning.ride_boosts"), "ride boosts", "бонусы к езде");
        FmLang.both(key("vat.seasoning.mob_effects"), "effects", "эффекты");
        FmLang.both(key("vat.seasoning.food"), "nutrition", "сытость");
        FmLang.both(key("vat.seasoning.flavour"), "flavours", "вкусы");
        FmLang.both(INFO_APOTHECARY_VAT,
                "Cooking mode «Create Basin and Mixer»: brews strong medicine, PP items, vitamins, X items, the Ability "
                        + "Capsule and Mega Showdown's soups. Driven from the top (at least 32 RPM; 128 RPM is normal speed, "
                        + "256 twice as fast). Fill it with water and put in the items of exactly one recipe, whole times: after "
                        + "half a second it brews batch after batch; a mixture of two recipes waits (empty hand with sneak "
                        + "takes it back). Power with Create: New Age: Forge Energy from wires on any side, tiers by the flow: "
                        + "I 24, II 80, III 512, IV 1536, V 3072, VI 6144 FE/t (speed ×1, ×1.5, ×2, ×3, ×4, ×5). It draws its "
                        + "tier, rises when the 64 000 FE buffer stays full and falls when it runs low; below a recipe's tier "
                        + "it warms up without brewing.",
                "Режим варки «Чаша и смешиватель Create»: варит сильные лекарства, предметы PP, витамины, X-предметы, "
                        + "Капсулу способности и супы Mega Showdown. Вращение сверху (от 32 об/мин; 128 об/мин — обычная "
                        + "скорость, 256 — вдвое быстрее). Залейте воду и положите предметы ровно одного рецепта, целое число "
                        + "раз: через полсекунды чан варит партию за партией; смесь двух рецептов ждёт (пустой рукой с Shift "
                        + "её можно забрать). Питание с Create: New Age — Forge Energy по проводам с любой стороны, ступень по "
                        + "потоку: I 24, II 80, III 512, IV 1536, V 3072, VI 6144 FE/т (скорость ×1, ×1,5, ×2, ×3, ×4, ×5). "
                        + "Чан берёт расход своей ступени, поднимается, когда буфер 64 000 FE держится полным, и опускается, "
                        + "когда он пустеет; ниже ступени рецепта разгоняется без варки.");
        FmLang.both(INFO_APOTHECARY_VAT_BURNER,
                "Cooking mode «Create Basin and Mixer»: brews strong medicine, PP items, vitamins, X items, the Ability "
                        + "Capsule and Mega Showdown's soups. Driven from the top (at least 32 RPM; 128 RPM is normal speed, "
                        + "256 twice as fast). Fill it with water and put in the items of exactly one recipe, whole times: after "
                        + "half a second it brews batch after batch; a mixture of two recipes waits (empty hand with sneak "
                        + "takes it back). Power: a Blaze Burner below runs it: lit is tier II, superheated is tier IV.",
                "Режим варки «Чаша и смешиватель Create»: варит сильные лекарства, предметы PP, витамины, X-предметы, "
                        + "Капсулу способности и супы Mega Showdown. Вращение сверху (от 32 об/мин; 128 об/мин — обычная "
                        + "скорость, 256 — вдвое быстрее). Залейте воду и положите предметы ровно одного рецепта, целое число "
                        + "раз: через полсекунды чан варит партию за партией; смесь двух рецептов ждёт (пустой рукой с Shift "
                        + "её можно забрать). Питание: горелка всполоха снизу — горящая даёт ступень II, раскалённая — IV.");

        // Display Link sources (0.8.0)
        for (String[] s : new String[][]{
                {"calibrator_progress", "Ball Calibrator: progress", "Калибратор шаров: ход работы"},
                {"calibrator_status", "Ball Calibrator: status", "Калибратор шаров: состояние"},
                {"apothecary_vat_progress", "Apothecary Vat: progress", "Аптечный чан: ход варки"},
                {"apothecary_vat_status", "Apothecary Vat: status", "Аптечный чан: состояние"},
                {"workers", "Pokémon at work", "Покемоны-рабочие"},
                {"healing_machine_charge", "Healing Machine: charge", "Лечебная машина: заряд"},
                {"healing_machine_power", "Healing Machine: power", "Лечебная машина: питание"},
                {"restoration_tank_progress", "Restoration Tank: progress", "Восстанавливающий резервуар: ход"},
                {"tm_machine_status", "TM Machine: status", "ТМ станок: состояние"},
                {"tm_machine_progress", "TM Machine: progress", "ТМ станок: ход печати"},
                {"pasture_count", "Pasture: Pokémon", "Пастбище: покемоны"}}) {
            FmLang.both(key("display_source." + s[0]), s[1], s[2]);
        }
        FmLang.both(key("display.healing_power.powered"), "⚡ %1$s FE/t · charge %2$s/%3$s", "⚡ %1$s FE/т · заряд %2$s/%3$s");
        FmLang.both(key("display.healing_power.emergency"), "Passive mode · %1$s s per full charge", "Пассивный режим · %1$s с на полный заряд");
        FmLang.both(key("display.healing_power.buffer"), "Buffer %1$s FE, no intake", "Буфер %1$s FE, питания нет");
        FmLang.both(key("display.tm_machine.no_move"), "No move chosen", "Приём не выбран");
        FmLang.both(key("display.tm_machine.printing"), "Printing: %1$s", "Печатает: %1$s");
        FmLang.both(key("display.tm_machine.full"), "Take out the TM: %1$s", "Заберите ТМ: %1$s");
        FmLang.both(key("display.tm_machine.missing"), "Needs: %2$s ×%3$s · %1$s", "Нужно: %2$s ×%3$s · %1$s");
        FmLang.both(key("display.tm_machine.ready"), "No redstone signal: %1$s", "Нет сигнала: %1$s");
        FmLang.both(key("display.calibrator.idle"), "Waiting", "Ожидает");
        FmLang.both(key("display.calibrator.no_die"), "No die", "Нет оснастки");
        FmLang.both(key("display.calibrator.overspeed"), "Overspeed!", "Перекрутка!");

        // Ponder
        for (Scene scene : PONDER_SCENES) {
            String base = FactorioMon.ID + ".ponder." + scene.id() + ".";
            FmLang.both(base + "header", scene.titleEn(), scene.titleRu());
            for (int i = 0; i < scene.texts().size(); i++) {
                FmLang.both(base + "text_" + (i + 1), scene.texts().get(i)[0], scene.texts().get(i)[1]);
            }
        }
    }

    private static void g(String path, String en, String ru) {
        FmLang.both(key("goggles.calibrator." + path), en, ru);
    }

    private static void sp(String path, String en, String ru) {
        FmLang.both(key("stamp_press.goggles." + path), en, ru);
    }

    private static void v(String path, String en, String ru) {
        FmLang.both(key("goggles.apothecary_vat." + path), en, ru);
    }

    private static void j(String path, String en, String ru) {
        FmLang.both(key("jei.calibrating." + path), en, ru);
    }
}
