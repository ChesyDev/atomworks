# Java guide

Gameplay code goes into `common/src/main/java/com/chesy/atomworks`. It is compiled against Create 6.0.10 on NeoForge and against the
unofficial Create 6.0.6 port on Fabric, so only use Create API that exists in both. Loader code goes through `platform/Services`.

Sources to look things up:

- Minecraft with NeoForge: `neoforge/build/moddev/artifacts/neoforge-21.1.219-sources.jar` (unzip into your scratch folder)
- Create on NeoForge: `/tmp/claude-0/s/341763019466/scratchpad/ref/create-neo`
- Create port on Fabric: `/tmp/claude-0/s/341763019466/scratchpad/ref/create-fab-src`

## Layout

| Package | Content |
|---|---|
| `element`, `fluid` | Data from `atomworks/*.json`: `Element`, `FluidDefinition`, `ChemicalFluid`, `FluidAmount` (mB) |
| `storage` | `MachineTank`, `MachineInventory` (input, catalyst, output slots), `MachineStorage` |
| `recipe` | `MachineRecipe`, `MachineRecipeType`, `HeatRequirement`, `RecipeInputs` |
| `machine` | `MachineBlockEntity` (slots, tanks, progress, sync, goggles), `HorizontalMachineBlock` (shaft at the back), `VerticalMachineBlock` (shaft from below), `TallMachineBlock` (2 high), `MachineUse`, `GoggleText` |
| `registry` | `ModBlocks`, `ModItems`, `ModFluids`, `ModSounds`, `ModComponents`, `Tab` |
| `event` | `CommonEvents`, `ClientEvents`: tick, HUD, setup, key and layer hooks for both loaders |
| `client/render` | `MachineRenderer`, `MachineShafts`, `FluidBoxes` |
| `client` | `MachineTooltips` for Create style item tooltips. `MachineSounds.loop(this, ModSounds.X, volume, pitch)` for looping machine sounds, call it in every client tick while the machine runs, it fades in and out on its own and limits how many are heard |
| `gametest` | `ModGameTests.add`, `MachineTests` |
| `content/<topic>` | One package per topic with `<Topic>Content.init()` (both sides) and `<Topic>Client.init()` (client only) |

Reference machine: the centrifuge in `content/chemistry` with its art in `tools/content/centrifuge.py`.

## Adding a machine

1. Art and data in `tools/content/<id>.py`, see `tools/art/STYLE.md`. The module writes models, textures, blockstate, item model, loot table and its lang keys:
   `block.atomworks.<id>`, `block.atomworks.<id>.tooltip.summary` (use `_underscores_` around words to highlight), optional `.tooltip.condition1` and `.tooltip.behaviour1`,
   `goggles.atomworks.<key>` for goggle lines. Run `python3 tools/build_assets.py <id>`.
2. Block and block entity in your content package, registered with `ModBlocks.register` and `ModBlocks.storageBlockEntity`. Static fields of the content class are created when `init()` runs.
3. Stress in `CommonEvents.SETUP`: `BlockStressValues.IMPACTS.register(block, () -> 4)` or `CAPACITIES` for generators.
4. Client: create `PartialModel`s as static fields of the client class (they must exist before models load), register the renderer, the render layer, and in `ClientEvents.SETUP` the shaft visual and tooltip.
5. Tests with `MachineTests.addRecipeTests(block, shaftSide)` or your own `ModGameTests.add`.

`createTanks` and `createInventory` run inside the super constructor, do not touch your own fields there. Fields of your class with initialisers are set after it.
`addBehaviours` also runs inside the super constructor.

Machines face `HORIZONTAL_FACING`, models are drawn facing north (front towards negative z).

Recipes, item tags, worldgen and crafting recipes belong to the data agent (`tools/content/recipes_*.py`). If you need a recipe changed, tell the agent `data-balance`.

## Client classes

Never load client classes from common code that runs on a dedicated server. Keep screens and renderers in `*Client`, `*Renderer` and `*Screen` classes,
and call them only from the client init, from packets to the client, or behind `level.isClientSide` through a client class.

## Tools

- `tools/dev/compile.sh [path fragment]` compiles both loaders behind a lock and prints errors, only yours when you pass a fragment such as `content/gas`.
  Other agents work in the same tree, so errors in files that are not yours can appear for a moment. Do not fix them, wait and try again.
- `tools/dev/gametest.sh <name prefixes> [neoforge|fabric] [your package]`, for example `gametest.sh cryocooler,column neoforge content/gas`, runs game tests on a headless server.
  It builds from a staging copy in `/tmp/atomworks-stage`. Packages of other agents that do not compile right now are replaced by their last good version, so you can always test.
  With your package as third argument your own compile errors are printed instead. About a minute per run, one run at a time, so run it when your code compiles and not after every edit.
- Do not start game clients, the lead does that with all machines together and sends you screenshots or problems.

## Rules

- No arrows and no dash characters like em dash in comments. Avoid comments that only repeat the code.
- One space around operators, never align with extra spaces.
- Only touch files of your topic. Never run git commands that change something, the lead commits.
- Player text is short and simple English.
- Server safe, no per tick recipe searches, no per tick network packets, no allocations in hot loops without need.
