# Compatibility and config

## Recipe viewers

JEI, EMI and REI show all machine recipes and info pages for things that no recipe makes, such as air and natural gas. One of them is enough. Click a sample in the [handbook](/guide/handbook) to open its recipes.

## Jade

Jade shows speed, contents and progress of the machines, and why one stands still.

## Sable and Create Aeronautics

Engines and balloon gas for flying ships, see [flying ships](./ships).

## Display Links

A Display Link reads temperature and flux of a Fission Core, temperature, steam and water of a Reactor Controller, and output and steam use of a Steam Turbine.

## Other mods

Items use the common `c:` tags : `c:ingots`, `c:nuggets`, `c:dusts`, `c:plates`, `c:storage_blocks` and `c:ores`. Recipes ask for the tags, so metals of other mods work too.

For datapacks there are some tags of our own.

| Tag | Contains |
| --- | --- |
| `atomworks:minerals/<id>` | One mineral |
| `atomworks:elements/<id>` | Everything that counts as a sample of an element |
| `atomworks:radiation_armor` | Armour where every piece stops a quarter of the radiation |
| `atomworks:radiation_shielding` | Blocks that stop radiation |
| `atomworks:moderators` | Blocks that raise the flux of a Fission Core |

## Config

The settings are in `config/atomworks.json`. The game reads them when it starts.

| Setting | Default | Meaning |
| --- | --- | --- |
| `radiation` | `true` | Radiation makes players sick. The dose is still measured when this is off |
| `radioactive_decay` | `true` | Very unstable elements turn into the next one with time |
| `boil_off` | `true` | Very cold liquids slowly turn into gas in normal tanks |
| `meltdown_destroys_blocks` | `true` | Meltdowns break blocks and start fires. The game rule `mobGriefing` has to allow it too |
| `explosions_break_blocks` | `true` | Explosions of alkali metals and gases break blocks. The game rule `mobGriefing` has to allow it too |
| `nuclear_bomb` | `true` | Nuclear Bombs can be started |
| `nuclear_bomb_radius` | `40` | Radius of the crater in blocks, from 8 to 96 |
| `dose_factor` | `1` | Multiplies every dose that players take |
| `symbols_on_items` | `true` | Shows the element symbol in the corner of element items. This one is for each player |
