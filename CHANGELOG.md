# Changelog

## 0.1.2

- With NEI Rewrite 1.5.0 or newer, the ten data dumps are also under NEI's options, in Tools > Data Dumps, as in GTNH.
- A fluid's entry in NEI no longer shows NEI's own stand-in item (`notenoughitems:fluid/...`) in the tooltip lines.
  It names the fluid and its block.
- The settings screen has the undo and reset buttons beside each row, as in GTNH.
- Turning "Minecraft / Forge" on or off now says that the game needs a restart.

## 0.1.1

- Updated for NEI Rewrite 1.5.0. If you use NEI Rewrite, you need 1.5.0 for clicking or pressing R on an arrow, the
  hover text over the arrows and the two container slots that follow your lookup.
- Each jar now accepts only the Minecraft version it was built for. The 26.4 NeoForge jar needs NeoForge 26.4.0.9-beta
  or newer.
- With NEI Rewrite 1.5.0, the Fluid Registry tank and fluid block slot no longer show the `1B` amount,
  as in GTNH.
- Looking up a renamed container on the Fluid Registry keeps the two container slots on its own pair, as in GTNH.
- The Dump buttons are greyed out outside a world, where several dumps came out empty or were not written.
- On a multiplayer server the Chest Loot dump no longer replaces an earlier file with an empty one.
- On Forge 1.20.1 a milk bucket is no longer shown as an empty container.
- The Ore Dictionary page shows the item you looked up, and tipped arrows and enchanted books of any kind find their
  pages.
- The entity dump keeps the class names of monsters in Peaceful on 26.2 and newer.
- The loaded mods dump no longer lists mods that a mod breaks, conflicts with or loads before as its dependencies.

## 0.1.0

- First version: the tooltip lines, the Fluid Registry and Ore Dictionary pages, the ten data dumps and the settings
  screen from GTNH's NEI-Integration 1.5.3, on 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 and 26.4.
