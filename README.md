# NEI Integration

A client-side quality of life mod ported from GT New Horizons for Minecraft 1.20.1 (Forge, Fabric) and 1.21.1, 26.1.2,
26.2, 26.3 and 26.4 (NeoForge, Fabric). It is a port of GTNH's
[NEI-Integration](https://github.com/GTNewHorizons/NEI-Integration) at tag 1.5.3, the version GTNH 2.9.0 ships. Not
affiliated with the GTNH team.

## What it adds

- Six tooltip lines: unlocalized name, internal name, maximum stack size, furnace burn time, Ore Dictionary names (item
  tags) and fluid contents.
- Two recipe pages, Fluid Registry and Ore Dictionary. Press R or U on a fluid, a container or an item in the recipe
  viewer to open them. The Ore Dictionary page opens with U only.
- Ten data dumps that write CSV files to `dumps/`.

The tooltip lines and the two pages are off until you turn them on. The pages need NEI Rewrite or JEI. Everything else
works without them.

## Settings

On NeoForge and Forge, open the mod list, pick NEI Integration and press Config. On Fabric, type `/neiintegration`, or use
Mod Menu if you have it installed. The settings are saved in `config/neiintegration.cfg`, in the same format GTNH writes.

Each tooltip line also has a Shift option and an Advanced option. With Shift on, the line shows only while a Shift key is
held. With Advanced on, it shows only in advanced tooltips (F3+H). Pages appear or disappear as soon as you press Done. The "Minecraft / Forge" switch turns both pages and all dumps off and needs a restart. It does not touch the
tooltip lines.

To write a dump, open the settings screen and pick Data Dumps, or run `/neiintegration dump <name>`, for example
`/neiintegration dump fluid`. The names are `loadedmod`, `chestloot`, `dimension`, `entity`, `tileentity`, `oredict`,
`fluid`, `fluidcontainer`, `recipehandler` and `inventory`.

## Differences from GTNH

- The Ore Dictionary no longer exists, so names are item tags such as `c:ingots/iron`.
- Fluid containers come from the loader's fluid API. Amounts are in mB.
- The unlocalized name is the translation key, such as `block.minecraft.stone`.
- A fluid with no block item, like water or lava, shows the fluid itself in the block slot.
- Fabric has no fluid density, and NeoForge 26.4 has no fluid types, so some values show `-`.
- The settings screen is built from vanilla widgets. It keeps the categories, names, hover text and buttons of GTNH's.
- The dumps are on the settings screen instead of NEI's options until NEI Rewrite can list them.
- With NEI Rewrite, the two pages differ in four ways: the arrows have no hover text; the recipe key (R) over an arrow
  does nothing; the fluid tank prints the amount (`1B`) and its tooltip also gets NEI's own lines (the amount and key
  hints); and after looking up one container, the two container slots still cycle through all of them. Clicking an arrow
  works. With JEI these work like GTNH.
- The dimension dump shows the dimension type and chunk generator class, with `-` for the class in multiplayer.
- Chest loot comes from loot tables on the integrated server. In multiplayer the dump says the server holds them.
- Entity IDs are the game's registry numbers, and `(global)` means `minecraft:`.
- Only source fluids are listed.
- The inventory dump includes the off hand, in slot 40.
- On 26.3 and 26.4 in multiplayer, burn times come from the game's own data files.
- The pages and switches for Pam's HarvestCraft, Railcraft, MineFactory Reloaded, Big Reactors and Electrical Age are not
  ported. Those are 1.7.10 mods.

## Building

`tools/build.sh all` builds every version. The jars to test land in `dist/dev/`. `tools/build.sh 26.2` builds one.

License: LGPL-3.0-or-later. The GTNH changes are LGPL-3.0-or-later and Tonius's original mod is MIT; see `LICENSE`,
`COPYING` and `COPYING.LESSER`.
