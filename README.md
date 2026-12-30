# Create: Cobbleworks

**Industrial Poké Ball production for Create and Cobblemon.**

Inspired by Factorio, **Create: Cobbleworks** turns Poké Balls from a crafting table recipe into a production line. You cut apricorn lids on a Mechanical Saw,
build mechanisms on sequenced assembly, stamp and press the parts, and finish every ball in the **Ball Calibrator**, a
kinetic machine where the speed of your shaft decides whether you get a ball, scrap or a bonus yield. Create's machines also
learn to work with Cobblemon blocks, so you can automate apricorn, berry and grain farms and the Healing Machine.

For Minecraft 1.21.1 on NeoForge.

Create: Cobbleworks is an independent fan project; it is not affiliated with or endorsed by Wube Software (Factorio), the Create Team or the Cobblemon team.

## Important: install JEI or EMI

By default Create: Cobbleworks removes the crafting table recipes of Poké Balls (`recipes.disableCobblemonBallCrafting`), so balls
are made on the Create lines instead. The lines have many steps and the recipes are the guide. **Install JEI (or EMI)** to
look them up. One plain Poké Ball stays craftable for the start: four red apricorns and a copper ingot
(`recipes.starterPokeBall`). Cobblemon balls also show a hint in their tooltip when their crafting recipe is switched off. If you would
rather keep Cobblemon's crafting recipes, set `disableCobblemonBallCrafting = false` in `config/factoriomon-common.toml`.

## New in 1.3.0

Set a Blaze Burner into the Poké Hearth: a strong Fire crew superheats it, and the steam engine runs at full speed.

![A Blaze Burner goes into the Poké Hearth, the fire turns blue and the steam engine speeds up](docs/assets/media/burner_in_the_hearth.gif)

The raid line: charge raidite, then build a better Wishing Piece in Mechanical Crafters. Needs Cobblemon Raid Dens; charging needs Create: New Age.

![Raidite is charged on a belt, an arm puts it into Mechanical Crafters, and a Wishing Piece comes out](docs/assets/media/raid_line.gif)

Everything else in this version is in the [changelog](CHANGELOG.md).

## What you get

### Ball production
- **Lids and blanks.** Apricorns are baked, washed and cut into lids (Mechanical Saw, or Slice & Dice's Slicer).
- **Copper workshop first.** Early balls (Poké Ball and its simple relatives) need no brass, Deployers or Nether:
  copper ingots, a Stamp Press, a Saw, a Mixer, a Press, a Basin and Spouts are enough.
- **Mechanisms and sequenced assembly.** Copper, iron and overcharged mechanisms, then a line per ball: Great, Ultra, Quick,
  Timer, Repeat, Dive, Net, Dusk, Luxury, Master and more.
- **Ball Calibrator.** A kinetic machine with a speed window for each ball tier. Hit the window and the ball is made; miss it
  and you get scrap that you can recycle. Two levers tune scrap and yield. It has goggles info, a Ponder guide and JEI
  recipes.
- **Stamp Press.** A kinetic press that stamps ball blanks for the higher tiers.

### Pokémon at work
Place one of these blocks against a Pasture, and its Pokémon start working there, up to four at each block:
- **Poké Dynamo**: Fighting, Ground, Rock and Steel Pokémon turn a shaft.
- **Poké Hearth**: Fire Pokémon heat a Basin, the Apothecary Vat or a steam engine boiler. Set a Blaze Burner into it
  to superheat and to bring the boiler to full heat.
- **Poké Spring**: Water Pokémon fill a tank with water.
- **Poké Freezer**: Ice Pokémon turn water into ice.
- **Poké Generator**: Electric Pokémon make Forge Energy.
- **Poké Treadmill**: one Pokémon of any type runs on the belt, where you can see it, and turns a shaft. It
  has to walk on land and fit on the belt; a faster Pokémon gives more power.

The first Pokémon of a Hearth or Spring crew stands at the block and breathes fire or sprays water at it, if it has room there.

Level, type and base stats decide how strong a crew is (on the treadmill the type does not matter), and berries keep it at full strength. Your Pokémon themselves are
never changed.

### Pokémon Radar
A 3D map of the land around you with the rare Pokémon on it, and a beam of light to the one you click. It runs on energy: charge
it on a Depot beside a Poké Generator or under an Energiser of Create: New Age. The Poké Ball on the map adds any other
Pokémon by name, and with Cobblemon Ultimate Notifier 1.10.0 or newer you also choose the rare kinds. The spyglass tells which
rare Pokémon can appear in the 3×3 chunks around you, and how likely each is.

### Help for new players
- **Advancements** lead from the first apricorn to the Master Ball.
- **Hints** on lids, blanks, mechanisms and scrap say what to do with them next.
- **Ponder scenes** show the ball lines, the machines and the Pokémon at work.

### Automation for Cobblemon blocks
- **Mechanical Harvester** picks ripe apricorns, berries, hearty grains and full-grown Tumblestone and leaves the plant
  standing. Apricorn leaves can be kept.
- **Mechanical Arms, funnels and chutes** work with gilded chests, campfire pots, the fossil machine, the display cases,
  the restoration tank and the TM Machine.
- **Restoration Tank** takes Organic Slurry from Pipes and Spouts and runs faster on Forge Energy.
- **Train conductor**: a wild Pokémon in front of the Train Controls drives a train by its schedule.
- **Healing Machine** can be taken down with a Create Wrench (optional setting).
- Each part has its own switch in `factoriomon-common.toml`.

### Optional cooking and held items
These are off by default, so a plain install behaves like Cobblemon:
- `recipes.cookingMode = CREATE`: the campfire pot is switched off. Candies, medicines, revives and sweets are made with the
  Mixer, Compactor and the **Apothecary Vat** instead.
- `recipes.heldItemMode = CREATE`: held items (type boosters, weather rocks, EV items, evolution items, battle items,
  legendary orbs), Mega and form items get Create lines, and their crafting table recipes are removed.
- `recipes.evolutionStones` and `recipes.createMachines` add more Create recipes.

### Changes to Create
- **Sandpaper** (`create:sand_paper` and `create:red_sand_paper`) needs two **Apricorn Crumbs** on top of paper and sand.
  The crumb comes from a washed apricorn in a Millstone or Crushing Wheels, which need no sandpaper. This replaces
  Create's own sandpaper recipes and has no config switch.

## Requirements

| Mod | Version | |
|---|---|---|
| Minecraft | 1.21.1 | required |
| NeoForge | 21.1.267+ | required |
| Create | 6.0.10 up to 6.1 | required |
| Cobblemon | 1.8.4 up to 1.9 | required |
| JEI or EMI | JEI 19+ | strongly recommended |

## Optional integrations

| Mod | What it adds |
|---|---|
| Create: New Age | Energiser steps, overcharged gold, Forge Energy for the Apothecary Vat |
| Create: Dragons Plus | Freezing for some lids, coloring and ending steps |
| Create: Slice & Dice | The Slicer cuts apricorn lids; the Sprinkler uses our slurry |
| Cobblemon: Mega Showdown | Plates, memories, orbs, masks and other form items on Create's machines; its held, Mega and other form items in held item mode `CREATE` |
| Brendon's Bottle Caps | The Golden Cap on a sequenced assembly |
| Cobblemon Raid Dens | Charged Raidite, cheers and the better Wishing Pieces on Create's machines |
| [Cobblemon Dual Names](https://www.curseforge.com/minecraft/mc-mods/cobblerutoggle) | Pokémon names in two languages of your choice, and a Russian translation of Cobblemon and 56 addons. The Russian texts of Cobbleworks are already in this mod |
| Jade | Tooltips for the Ball Calibrator, the Apothecary Vat and the Pokémon at work |

Everything works without them: every Poké Ball has a recipe without New Age. Only Mega Showdown's own items need Mega Showdown.

## Servers

Create: Cobbleworks is needed on both the server and the clients. The mod id stays `factoriomon`, so the config files keep that name. Settings live in `config/factoriomon-common.toml` (which recipes
exist) and `factoriomon-server.toml` (numbers, synchronised to clients; it lives in the world's `serverconfig/` folder). Change the common file before the world loads.

## Compatibility

Not meant to be installed together with **Create Cobblemon Balls Overhaul**: both add Poké Ball recipes.
Create: Cobbleworks replaces it.

## Building

Java 21.

```
./gradlew build              # mod jar in build/libs
./gradlew runData            # regenerates src/generated/resources
./gradlew runGameTestServer  # headless game tests
./gradlew test               # unit tests
```

## Support

The mod is free. If you enjoy it, you can [support me on Ko-fi](https://ko-fi.com/zomotsu).

## License

MIT © 2026 Zomotsu, see [`LICENSE`](LICENSE). 85 textures by xKcinnay (MIT) and 17 derived from them, 10 derived from
Cobblemon (MPL-2.0), the rest by Zomotsu. Details in [`CREDITS.md`](CREDITS.md).

What is new in each version: [`CHANGELOG.md`](CHANGELOG.md).
