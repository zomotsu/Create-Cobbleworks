# Changelog

## 1.7.0

- The map of the Pokémon Radar opens much more smoothly: the land is built little by little, the world behind the map is not drawn, and the map is remembered for two minutes, so the next look is instant.
- While the first map loads, a Poké Ball turns on the screen, and the bar under it shows how much of your land is ready. The radar uses no energy until the map is there.
- New setting: how much of your render distance the map shows, 25, 50, 75 or 100%. The radar still tells you about the nearest Pokémon beyond the map.
- New on the map: a spyglass, "Who can appear here?". Switch on the kinds you want (Legendary, Mythical, Ultra Beasts, Paradox) and press "Look around": it lists the Pokémon of these kinds that can appear in the 3×3 chunks around you at this time and in this weather, and beside each the chance: its share among all wild Pokémon that appear there now. It uses half of a full charge, 500,000 FE. Cobblemon alone does not make rare Pokémon appear by themselves, addons and datapacks do; without them the search says so and costs nothing.
- The server and the players need the same version of the mod. Your worlds and settings are kept.

## 1.6.1

- The beam of the Pokémon Radar has a new look: a bright light with rings that run up it, and waves on the ground around the Pokémon.
- It is wider for bigger Pokémon and grows with distance, so you can find it from far away. It still comes out of the ground when the Pokémon is in a cave.
- Nothing else changes, and your worlds and settings are kept.

## 1.6.0

- The settings are easier to use. A panel on the left explains the option under the pointer and shows with a small picture what it does: what goes in, on which machine, and what comes out.
- Search in all settings at once: just start typing. All sections are on one page now, and each shows how many options you changed.
- An arrow beside every changed option brings its default back.
- On and off are switches now, a button that opens another page has an arrow, and a button with several choices has a dot for each.
- Nothing changes in recipes, machines or worlds, and your settings are kept.

## 1.5.0

- Add your own Pokémon to the map of the Pokémon Radar: click the Poké Ball in its corner, type a name and pick from the list. Names work in English and in the language of your game. Click a Pokémon on the list again to take it off.
- The list is saved on your computer and changes the map at once. It works with and without Cobblemon Ultimate Notifier, and adds to what you chose there.
- The Pokémon Radar is made from an echo shard instead of a nether star.

## 1.4.0

- New item: the Pokémon Radar. It opens a 3D map of the loaded area around you with the rare Pokémon on it, and in caves and buildings it shows the level you stand on. Two buttons on the map, or the up and down arrows, show the levels above and below, up to 12 blocks away.
- Click a Pokémon on the map to mark it with a beam of light that only you see. It follows the Pokémon until it is caught or leaves.
- The radar runs on energy (FE): the map takes 20 FE per tick, a beam 25,000 FE. Lay the radar on a Depot that touches a Poké Generator to charge it, and Goggles show how full it is. An Energiser of Create: New Age charges it on a Depot or a belt. In a hurry, right-click a Poké Generator with it.
- Two Ponder scenes show the radar, and it has a page in JEI.
- It works on its own and shows legendary, mythical, Ultra Beast, Paradox and shiny Pokémon. With Cobblemon Ultimate Notifier 1.10.0 or newer you choose who is shown on the new page Map of its settings.
- A server can turn the radar off with `radar.enabled`.

## 1.3.3

- New settings screen: every option has an icon, a short line that says what it does right now, and a place under a clear heading. Options for a mod you do not have are greyed out and name the mod.
- Nothing changes in recipes, machines or worlds, and your settings are kept.

## 1.3.2

- New sprites for eleven items. The Charged Ability Capsule, the Charged Raidite, the Dormant Ability Patch and the Heated Weather Rock Blank now show the item they are made from, with a glowing rim, a spark or embers over it. The Elite Alloy, the Precision Calibration Die, the Unfinished Mega Stone, the Energized Mega Core and the three stages of the Golden Bottle Cap are redrawn to match the items next to them.
- The wiki is now V2.0, in English and Russian: night and day themes in eight colours, all 19 Ponder scenes with their steps, recipes of an item in one click, the whole chain down to raw materials, a calculator for a batch of balls and a search that finds items.
- With or without Create: New Age: choose it once in the menu of the wiki, and it shows only the recipes you can use.

## 1.3.1

- The Poké Dynamo gives a quarter more: a full crew at level 100 carries up to 2,500 SU instead of 2,000, or 2,750 with the bonus for one species. Dynamos already placed get it too.
- Ice of the Poké Freezer has steady work: a Mixer turns a block of ice and 1000 mB of lava into obsidian, without heat.
- More uses for ice in a Mixer: ice, a snow block and a bucket make a Powder Snow Bucket. In cooking mode CREATE, two glass bottles, a Rawst Berry and ice make two Burn Heals.
- Hold Shift on a machine of the mod to read what it does and how to start it, as with the blocks of Create.
- The first advancement of the working Pokémon now says what to build and where to put it.
- Tier II of the Apothecary Vat needs 80 FE/t instead of 128, so one Poké Generator with a strong crew can reach it. A world that already has a server config keeps its old number: set `apothecaryVat.tier2` to 80 there.

## 1.3.0

### The Poké Hearth and the Blaze Burner

- Right-click a Poké Hearth with a Blaze Burner to set it in. Only then the hearth superheats and brings a steam engine boiler to full heat. Break the hearth to get the burner back.
- Without a burner the hearth still heats a Basin and the Apothecary Vat like a lit Blaze Burner, and warms a boiler passively.
- Superheating with a burner set in takes twice the berries.
- Hearths placed before 1.3.0 keep their heat and need no burner. Break one and place it again, and it follows the new rule.
- With Create: New Age: a new Ponder scene shows Heat Pipes and a Stirling Engine on the heat of a hearth.
- New setting: `workers.hearthNeedsBurner`. Off: every hearth works as in 1.2.1.

### A raid line for Cobblemon Raid Dens

Only with Cobblemon Raid Dens. No new blocks, one new item.

- **Charged Raidite**: raidite with 150,000 FE in the Energiser of Create: New Age. Without New Age: raidite, an electron tube and gilded enamel in a superheated Mixer.
- **Cheers** can now be made: Charged Raidite, two battle items (two Max Potions for the Heal Cheer), a level II potion from a Spout, a charge and a Press.
- **Wishing Piece from three stars**: Mechanical Crafters, four Charged Raidite, an overcharged diamond (a block of diamond without New Age) and a precision mechanism.
- **Wishing Piece from five stars**: a superheated Mixer, a piece from three stars, a nether star, an elite alloy and two Charged Raidite.
- The crafting table recipes of these two Wishing Pieces are removed. The simpler ones stay.
- New setting: `recipes.raidDensLine`. Off: everything as in Raid Dens.

### A form item line for Mega Showdown

Only with Mega Showdown. No new blocks or items. Mega Showdown itself has no recipe for these 47 items.

- **The 17 plates of Arceus**: a stamped sturdy blank, the gem block and the booster of the type, netherite scrap, gilded enamel, 100,000 FE and a Press.
- **The Legend Plate**: 25 Mechanical Crafters, all 17 plates (they are used up), four elite alloys and four overcharged diamonds.
- **The 17 memories of Silvally**: a copper circuit, a gem of the type, a precision mechanism, overcharged golden wire, 50,000 FE and a Press.
- **Twelve more**: the Adamant Crystal, Lustrous Globe, Griseous Core, Red and Blue Orb, Rusted Sword and Shield, three masks of Ogerpon, the Reveal Glass and the Prison Bottle.
- Without New Age the charge is replaced by a precision mechanism and gilded enamel.
- New setting: `recipes.formLine`. It works in both held item modes.

### Form items in held item mode CREATE

- The crafting table recipes of 17 more items of Mega Showdown are removed, and Create's machines make them: the DNA Splicer, N-Lunarizer, N-Solarizer, Reins of Unity, the five Rotom appliances and the catalogue, four nectars, the Dynamax Candy, the Power Spot and the Reassembly Unit.
- Crafting table recipes that other mods add for the 47 items of the line are removed too while the line is on.
- Still made at the crafting table: caps and other cosmetics, Tera Pouches, the pedestal, and packing and building blocks.

### A stronger Poké Treadmill

- The runner gives half as much again: 450 to 750 SU at level 100 instead of 300 to 500. An average Pokémon of level 50 now matches a Water Wheel.
- Treadmills already built get it too. Berries and speed (32 RPM) are the same.

### Clearer settings

- The settings screen (Mods, Create: Cobbleworks, Config) has headings, short names that fit, and plain descriptions with the default value.
- Options of mods that are not installed are grey and say which mod they need.
- After a change of recipes in a single-player world the screen offers to enter the world again.
- The files, the names of the options in them and your values stay as they were.

## 1.2.1

### Fire and water you can see

- The first of a Fire crew stands in front of the Poké Hearth and breathes fire at it. The flames follow the heat: small, full, and blue when it superheats.
- The first of a Water crew stands in front of the Poké Spring and sprays water at it while the tank fills.
- It needs firm ground and free room at a side of the block. Without room it works out of sight, as before. So do swimmers, floaters and Pokémon wider than 2.5 blocks.
- Fire and water are only particles: nothing burns and nothing gets wet. Heat, water and berries are the same as in 1.2.0.
- `workers.visible` now switches this off as well.

## 1.2.0

### Poké Treadmill

A Pokémon of the Pasture runs on the belt, and everybody can see it work.

- Two blocks long. Placed beside a Cobblemon Pasture it turns its open end to it by itself. The shaft goes across that half and turns at 32 RPM.
- One Pokémon of any type runs on it, as long as it walks on land and is not wider than 1.75 blocks.
- Level and base Speed decide the stress capacity: 300 to 500 SU at level 100.
- With berries it runs. A hungry one walks and works at half strength. A redstone signal gives it a break.
- Berries, redstone and comparators work at both halves.
- The other blocks at the same Pasture choose their Pokémon first, so your crews of 1.1.0 stay as they are.
- Crafted from dried kelp, shafts, an andesite casing and apricorn planks. With a Ponder scene, JEI info, goggles, Display Links and optional Jade tooltips.
- New settings: `workers.visible` shows the runner on the belt, `workers.treadmillMaxWidth` is the widest Pokémon that fits.

### Other

- Russian texts call each thing by one name, the one Create and Cobblemon use.

## 1.1.0

### Pokémon at work

Five new blocks stand against a Cobblemon Pasture and put its Pokémon to work, up to four at each block.

- **Poké Dynamo**: Fighting, Ground, Rock and Steel Pokémon turn a shaft at 32 RPM.
- **Poké Hearth**: Fire Pokémon heat a Basin, the Apothecary Vat or a steam engine boiler.
- **Poké Spring**: Water Pokémon fill a tank with water.
- **Poké Freezer**: Ice Pokémon turn water into ice.
- **Poké Generator**: Electric Pokémon make Forge Energy and hand it to the machines that touch it.
- Level, type and base stats decide how strong a crew is. Berries keep it at full strength, and four of one species get a bonus.
- Crews never change your Pokémon: not their fullness, health, friendship or experience.
- Goggles, comparators, Display Links and optional Jade tooltips show how a crew is doing.

### Easier for new players

- 17 advancements lead from the first apricorn to the Master Ball. The Pokémon at work have a branch of their own.
- Parts of the ball lines say in their tooltip what to do with them next (`hints.nextStep`).
- One plain Poké Ball can be made at the crafting table from four red apricorns and a copper ingot (`recipes.starterPokeBall`).
- Eleven new Ponder scenes and a Cobbleworks section in the Ponder index.

### Automation

- Mechanical Harvesters pick full-grown Tumblestone and plant one stone back (`automation.harvestTumblestone`).
- The TM Machine works with Mechanical Arms, funnels and chutes, and Display Links read it (`automation.tmMachines`).
- A wild Pokémon can be a train conductor: a Ponder scene shows how, and a hint warns you that your own Pokémon goes back into its ball.
- The Restoration Tank takes Forge Energy from any source, no longer only with Create: New Age.
- Ice can be milled into snowballs. With `recipes.evolutionStones` on, a Water Stone and blue ice make an Ice Stone.

### Other

- Russian names of Create and Cobblemon blocks now match the ones in the game.
