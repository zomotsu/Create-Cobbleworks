# Changelog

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
