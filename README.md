![Create: Atomworks](docs/banner.png)

# Create: Atomworks

A tech addon for [Create](https://modrinth.com/mod/create). It brings all 118 elements of the periodic table and a chain of modern machines that run on rotation: air separation, electrolysis, chemistry, semiconductors, reactors, a particle accelerator and a fusion reactor.

Minecraft 1.21.1, NeoForge and Fabric.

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
| Ion Injector, Beam Pipe, Superconducting Magnet, Collision Chamber | A particle accelerator ring you lay out yourself, it makes the elements 100 to 118 |
| Fusion Reactor | The last power source |

**And more.** A periodic table handbook that fills up as you find elements, an element display wall, gas discharge lamps, a Bunsen burner with real flame colours, radiation with a hazmat suit and a Geiger counter, canisters, a hydrogen jetpack, a plasma cutter, titanium and tungsten carbide gear, connected casings, Ponder scenes, and advancements.

| | |
|---|---|
| ![Items](docs/images/inventory.jpg) | ![Periodic Handbook](docs/images/handbook.jpg) |
| ![Storage blocks](docs/images/blocks.jpg) | ![Ores](docs/images/ores.jpg) |
| ![Particle accelerator](docs/images/accelerator.jpg) | ![Gas lamps](docs/images/lamps.jpg) |

![Ponder scenes](docs/images/ponder.jpg)

## Textures

Every group of metals has its own surface: polished, soft, forged, minted, riveted, brushed or glowing. Bars, plates and storage blocks share it, so you can tell them apart by more than the color. Minerals have the shape of the real thing.

**Ingots**

![Ingots](docs/images/textures/ingots.png)

**Nuggets**

![Nuggets](docs/images/textures/nuggets.png)

**Plates**

![Plates](docs/images/textures/plates.png)

**Minerals and crystals**

![Minerals and crystals](docs/images/textures/minerals.png)

**Storage blocks**

![Storage blocks](docs/images/textures/blocks.png)

**Ores**

![Ores](docs/images/textures/ores.png)

**Tools, armour and the handbook**

![Tools, armour and the handbook](docs/images/textures/equipment.png)

**Components**

![Components](docs/images/textures/components.png)

**Ion traps, elements 100 to 118**

![Ion traps](docs/images/textures/ion_traps.png)

## Requirements

| Loader | Needs |
|---|---|
| NeoForge 21.1 | [Create](https://modrinth.com/mod/create) 6.0.6 or newer |
| Fabric | Fabric API and the unofficial Fabric port of Create 6.0.6 ([source](https://github.com/Bomb-Shelter/Create), [jar](https://mvn.devos.one/snapshots/com/simibubi/create/create-fucked-up-1.21.1/)). There is no official Create for Fabric on 1.21.1 |

Optional: JEI, EMI or REI for recipes, Jade for tooltips. NEI has no version for 1.21.1.

## How to start

1. Mine cassiterite, galena, pentlandite and chromite. Crush them with Create crushing wheels.
2. Make steel, then stainless steel. Craft the Periodic Handbook.
3. Build an Electrolyzer and a Chemical Reactor. Make acids and aluminum.
4. Build an Atmospheric Intake, a Cryocooler and a Distillation Column. Argon lets the Arc Furnace make titanium and tungsten.
5. Grow silicon, etch circuits, and work your way up to the reactor and the accelerator.

Hold Shift on a machine for a short description, press W on it for its Ponder scene, and wear Engineer's Goggles to see what a machine is waiting for.

## Development

Needs Java 21, Python 3 with numpy and Pillow, and Node 22 for the test scripts.

Textures, models, sounds, recipes, tags and language files are written by Python:

```bash
python3 tools/build_assets.py
```

Draw the texture pictures of this page again after a change:

```bash
python3 tools/art/gallery.py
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
