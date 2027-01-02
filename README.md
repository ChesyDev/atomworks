![Create: Atomworks](docs/banner.png)

# Create: Atomworks

A tech addon for [Create](https://modrinth.com/mod/create). It brings all 118 elements of the periodic table and a chain of modern machines that run on rotation: air separation, electrolysis, chemistry, semiconductors, reactors, a particle accelerator and a fusion reactor.

Minecraft 1.21.1, NeoForge. Version 1.1.2 is the last one for Fabric and for Minecraft 1.20.1.

![Burning fusion reactor](docs/images/fusion.jpg)

![Machines at work](docs/images/machines.jpg)

## What is in it

**All 118 elements.** Metals, crystals, gases, liquids and, for the last nineteen, a few atoms in an ion trap. Every element can be made in survival and every one has a use.

![Handbook page of titanium](docs/images/element.jpg)

**Item processing.** 24 minerals hide the elements. Crush them for the easy part, or leach them in acid and split the slurry in a centrifuge for the rare traces.

**Gas processing.** Gases are fluids, so Create pipes, pumps, tanks, spouts and drains just work. Suck in air, cool it down to a liquid and split it into oxygen, nitrogen, argon and the noble gases. The Nether and the End have their own air.

**Fluid processing.** Brine, acids, slurries, heavy water, liquid helium, 55 fluids in total.

| Machine | What it does |
|---|---|
| Atmospheric Intake | Collects air, sea water, or gas from natural vents |
| Cryocooler | Turns gases into cryogenic liquids |
| Distillation Column | Splits a liquid into up to six fractions, one per tray |
| Electrolyzer | Splits water, brine and molten salts, one product on each side |
| Centrifuge | Splits items and slurries by weight, enriches uranium |
| Chemical Reactor | Up to three items and three fluids, heat and a catalyst |
| Arc Furnace | Steel, titanium, tungsten and special alloys |
| Crystal Puller | Grows silicon, gallium arsenide, ruby and garnet |
| Laser Etcher | Etches wafers on belts and depots, the lens decides what it can do |
| Gas Turbine, Solar Array, Radioisotope Generator | Rotation from gas, sun and decay |
| Accumulator | Stores rotation and gives it back with a redstone signal |
| Fission Core, Graphite Moderator, Control Rod Drive | Build your own reactor under a Create boiler. Watch the temperature |
| Reactor Controller, Reactor Casing, Reactor Port | A pressure vessel for many cores that makes steam |
| Steam Turbine, Cooling Tower | Up to seven stages in a row turn steam into a lot of rotation and get the water back |
| Breeding Blanket, Spent Fuel Rack, Cryogenic Tank | Make tritium, cool used fuel under water, keep liquid gases cold |
| Rocket Engine, Nuclear Thermal Engine, Lifting Gas Valve | Engines and balloon gas for ships of Sable and Create Aeronautics |
| Electric Generator, Electric Motor, Cables, Lithium Battery | Turn rotation into FE and back, works with machines of other mods |
| Control Gauge, Warning Light, Alarm Siren, Emergency Button | A control room up to 64 blocks away from your reactor |
| Waste Cask, Nuclear Bomb | Lock nuclear waste away, or make a very big hole. The bomb can be turned off in the config |
| Ion Injector, Beam Pipe, Superconducting Magnet, Collision Chamber | A particle accelerator ring you lay out yourself, it makes the elements 100 to 118 |
| Fusion Reactor | The last power source |

**And more.** A periodic table handbook that fills up as you find elements, an element display wall, gas discharge lamps, a Bunsen burner with real flame colours, radiation with a hazmat suit and a Geiger counter, canisters, a hydrogen jetpack, a plasma cutter, titanium and tungsten carbide gear, connected casings, Ponder scenes, and advancements.

![Tools and armour](docs/images/gear.jpg)

| | |
|---|---|
| ![Items](docs/images/inventory.jpg) | ![Periodic Handbook](docs/images/handbook.jpg) |
| ![Storage blocks](docs/images/blocks.jpg) | ![Ores](docs/images/ores.jpg) |
| ![Particle accelerator](docs/images/accelerator.jpg) | ![Gas lamps](docs/images/lamps.jpg) |

![Ponder scenes](docs/images/ponder.jpg)

## Requirements

| Loader | Needs |
|---|---|
| NeoForge 21.1 | [Create](https://modrinth.com/mod/create) 6.0.6 or newer |

Optional: JEI, EMI or REI for recipes, Jade for tooltips, [Sable](https://modrinth.com/mod/sable) and [Create Aeronautics](https://modrinth.com/mod/create-aeronautics) for flying ships. NEI has no version for 1.21.1.

## How to start

1. Mine cassiterite, galena, pentlandite and chromite. Crush them with Create crushing wheels.
2. Make steel, then stainless steel. Craft the Periodic Handbook.
3. Build an Electrolyzer and a Chemical Reactor. Make acids and aluminum.
4. Build an Atmospheric Intake, a Cryocooler and a Distillation Column. Argon lets the Arc Furnace make titanium and tungsten.
5. Grow silicon, etch circuits, and work your way up to the reactor and the accelerator.

Hold Shift on a machine for a short description, press W on it for its Ponder scene, and wear Engineer's Goggles to see what a machine is waiting for.

## New release

1. Raise `version` in `gradle.properties` and add a section with the same number to `CHANGELOG.md`.
2. Merge it into `main`. GitHub builds the jar, uploads them to CurseForge and sets the tag.

Needs the repository secret `CURSEFORGE_TOKEN` and the repository variable `CURSEFORGE_PROJECT_ID`. Files are marked as beta, set the variable `CURSEFORGE_RELEASE_TYPE` to `stable` to change that. The workflow "Upload to CurseForge" can also be started by hand.

## Development

Needs Java 21, Python 3 with numpy and Pillow, and Node 22 for the test scripts.

Textures, models, sounds, recipes, tags and language files are written by Python:

```bash
python3 tools/build_assets.py
```

Build the jars:

```bash
./gradlew build
```

Run headless game tests:

```bash
tools/dev/gametest.sh centrifuge,electrolyzer neoforge
```

Start a client with the [MCTest](https://mctest.coolerpromc.com/) control API, with another recipe viewer if you like:

```bash
./gradlew :neoforge:runClient -Pmctest -Pviewer=emi
```

More: [design](docs/DESIGN.md), [Java guide](docs/JAVA.md), [machine art guide](tools/art/STYLE.md), [texture rules](.claude/skills/minecraft-textures/SKILL.md).

## License

MIT. Create is made by the Create Team. This addon uses none of its textures or models in its files, it only refers to them at runtime.
