# Create: Atomworks, design contract

Everyone who works on the mod follows this file. Ids listed here are final.

- Mod id `atomworks`, package `com.chesy.atomworks`, Minecraft 1.21.1, Java 21.
- NeoForge with the official Create 6.0.10. Fabric with the unofficial port of Create 6.0.6, there is no official one for 1.21.1.
- Gameplay code lives in `common`. It is compiled twice, against NeoForge and against Fabric. Only use Create API that exists in both.
- Everything is powered by Create rotation. No FE or other energy system. "Electric" machines have a built in dynamo.
- Machines work like Create machines: no GUI, contents are visible, items and fluids go in by hand, funnel, belt or pipe, goggles show details.
- Gases are fluids, so Create pipes, pumps, tanks, spouts and drains work with them.

## Data files (single source of truth)

`common/src/main/resources/atomworks/*.json`, read by Java at startup and by the Python generator.

- `elements.json` 118 elements. `kind` decides which items exist:
  - `metal`: `<id>_ingot`, `<id>_nugget`, `<id>_dust`, plus `<id>_block` if `block`, `<id>_plate` if `plate`
  - `crystal`: item `<id>` (carbon uses item id `graphite`), `<id>_dust` (`graphite_dust`), plus `<id>_block` (`graphite_block`) if `block`
  - `existing`: iron, copper, gold, zinc use the vanilla and Create items. We only add `<id>_dust`
  - `fluid`: fluid `<id>`, no item
  - `trapped`: item `<id>_ion_trap`, a few atoms held in a magnetic trap
  - `shape` is the art form of the ingot: ingot, button, bar, rod, puck, jar (alkali metal in an oil jar)
- `fluids.json` 55 fluids. `kind` is gas, liquid, cryo, molten, metal or slurry and selects the base texture, `color` tints it.
- `minerals.json` 24 minerals. Item `<id>` for each (native_sulfur drops the item `sulfur`, manganese_nodule is a block item).
  - `overworld`: blocks `<id>_ore` and `deepslate_<id>_ore`
  - `nether`: `nether_cinnabar_ore`, `nether_sulfur_ore`. `end`: `end_iridosmine_ore`. `ocean`: block `manganese_nodule` on the sea floor
- `alloys.json`: `<id>_ingot` always, `<id>_nugget`, `<id>_plate`, `<id>_block` by flag

## Material and component items

`alumina`, `caustic_soda`, `yellowcake`, `enriched_uranium`, `depleted_uranium`, `slag`, `anode_sludge`,
`light_lanthanide_concentrate`, `heavy_lanthanide_concentrate`, `platinum_group_residue`,
`graphite_electrode`, `carbon_fiber`, `polymer_sheet`, `silicon_boule`, `silicon_wafer`, `gallium_arsenide_boule`, `gallium_arsenide_wafer`,
`ruby_boule`, `ruby_lens`, `garnet_boule`, `garnet_lens`, `empty_excimer_cell`, `excimer_cell`,
`basic_circuit`, `processor`, `quantum_processor`, `solar_cell`, `lithium_cell`, `neodymium_magnet`, `samarium_magnet`,
`superconducting_wire`, `superconducting_coil`, `turbine_blade`,
`empty_fuel_rod`, `uranium_fuel_rod`, `mox_fuel_rod`, `thorium_fuel_rod`, `spent_fuel_rod`, `control_rod`,
`empty_ion_trap`, `red_phosphor`, `green_phosphor`, `blue_phosphor`, `fertilizer`, `iodine_tablets`

## Equipment items

`canister` (2000 mB of any fluid), `periodic_handbook`, `spectrometer`, `geiger_counter`,
`hazmat_helmet`, `hazmat_chestplate`, `hazmat_leggings`, `hazmat_boots`,
`titanium_sword`, `titanium_pickaxe`, `titanium_axe`, `titanium_shovel`, `titanium_hoe`,
`titanium_helmet`, `titanium_chestplate`, `titanium_leggings`, `titanium_boots`,
`tungsten_carbide_pickaxe`, `tungsten_carbide_axe`, `tungsten_carbide_shovel`, `tungsten_carbide_sword`,
`plasma_cutter`, `hydrogen_jetpack`

## Machines and technical blocks

| Block | Role | Recipe type |
|---|---|---|
| `atmospheric_intake` | Fan compressor, makes `air`, `nether_air` or `end_air` by dimension. Facing a gas vent it takes that gas, facing water in an ocean it takes `seawater` | none |
| `cryocooler` | Twin piston cooler, gas to cryogenic liquid | `liquefaction` |
| `distillation_base` + `distillation_tray` | Column, output n leaves at tray n from the bottom | `distillation` |
| `electrolyzer` | Cathode product on the left, anode product on the right | `electrolysis` |
| `centrifuge` | Splits items and slurries by weight | `centrifuging` |
| `chemical_reactor` (2 tall) | Up to 3 items and 3 fluids, optional catalyst, heat from a Blaze Burner below | `reacting` |
| `arc_furnace` (2 tall) | Alloys and refractory metals, optional shield gas | `arc_smelting` |
| `crystal_puller` (2 tall) | Grows boules | `crystal_growing` |
| `laser_etcher` | Works on belts and depots like a press, needs a lens | `laser_etching` |
| `gas_turbine` | Burns gas for rotation | `turbine_fuel` |
| `accumulator` | Stores rotation, charges when unpowered, gives it back with redstone | none |
| `solar_array` | Small passive generator | none |
| `radioisotope_generator` | Passive generator, isotope decays to its daughter | `decay` |
| `fission_core` | Fuel channel, heats a Create boiler above it, neutron flux between neighbours | `fission`, `irradiation` |
| `graphite_moderator` | Raises flux of neighbours | none |
| `control_rod_drive` | Redstone lowers the rod and cuts flux | none |
| `ion_injector` | Start of the accelerator ring, takes rotation and the projectile | none |
| `beam_pipe` | Ring segment, straight and corner | none |
| `superconducting_magnet` | Ring segment that adds energy, needs `liquid_helium` | none |
| `collision_chamber` | Holds the target, gives the product | `collision` |
| `fusion_controller`, `fusion_vessel`, `fusion_coil`, `fusion_glass` | Tokamak multiblock | `fusion` |
| `element_display` | Wall tile for one element, light up all 118 | none |
| `bunsen_burner` | Flame test, colour depends on the element | none |
| `natural_gas_vent`, `brimstone_vent` | World generated gas sources | none |

Decoration: `stainless_steel_casing`, `titanium_casing`, `lead_lined_casing` (blocks radiation), `lab_tiles`, `dark_lab_tiles`, `hazard_block`,
`reinforced_glass`, `lead_glass` (blocks radiation), `server_rack`, `vent_grate`, `red_led_panel`, `green_led_panel`, `blue_led_panel`, `white_led_panel`,
`empty_lamp`, `helium_lamp`, `neon_lamp`, `argon_lamp`, `krypton_lamp`, `xenon_lamp`, `radon_lamp`, `hydrogen_lamp`, `nitrogen_lamp`, `mercury_lamp`, `sodium_lamp`

## Recipes

One JSON format for all machine recipe types, the same on both loaders, amounts in mB. See `Gen.machine_recipe` in `tools/gen/generator.py`.
Limits per type (items in, fluids in, items out, fluids out):
liquefaction 0,1,0,1. distillation 0,1,1,6. electrolysis 1,1,2,2. centrifuging 1,1,6,2. reacting 3,3,2,2 plus catalyst.
arc_smelting 4,1,2,0. crystal_growing 3,1,1,0. laser_etching 1,0,1,0 with the lens as catalyst.
turbine_fuel 0,1,0,1 with `energy` = stress units and `speed` = rpm. decay 1,0,1,0 with `energy` = stress units.
fission 1,0,1,0 with `energy` = heat. irradiation 1,0,1,0 with `duration` = needed flux ticks. collision 1 item or 1 item plus 1 fluid or 2 items, 0,1,0 with `energy` = beam energy. fusion 0,2,0,1 with `energy` = stress units.
`duration` is in ticks at 64 RPM, machines run faster with more speed. `heat` is none, heated or superheated.

## Tags

Both loaders use the common `c:` namespace on 1.21.1. Our items are added to `c:ingots/<id>`, `c:nuggets/<id>`, `c:dusts/<id>`, `c:plates/<id>`,
`c:storage_blocks/<id>`, `c:ores/<mineral>` and the parent tags (`c:ingots`, ...). Recipes always use these tags as inputs so other mods fit in.
Own tags: `atomworks:minerals/<id>`, and `atomworks:elements/<element id>` which holds every item that counts as a sample of the element.
Tag folders are singular on 1.21.1: `tags/item`, `tags/block`, `tags/fluid`. The same goes for `recipe`, `loot_table`, `advancement`, `structure`.

## Progression

1. Andesite and brass Create. Mine minerals, crush them, smelt steel, tin, lead, nickel. Handbook, element displays.
2. Stainless steel: electrolyzer, chemical reactor, centrifuge, atmospheric intake. Acids, aluminum, titanium.
3. Cryogenics: cryocooler and distillation column. Noble gases, lamps, argon shielding, arc furnace for refractory metals.
4. Electronics: crystal puller, laser etcher, circuits, magnets, batteries, solar.
5. Nuclear: enrichment, fission core, isotopes, hazmat, radiation, generators.
6. Accelerator: elements 100 to 118. Fusion as the final power source.

## Writing rules

- No arrows and no dash characters like em dash in comments or text. Avoid comments that are not needed.
- One space around `=` and `:`, never align with extra spaces.
- Player text uses short and simple English.
- Never copy textures or models from Create or Minecraft into this repo. Referencing them by id at runtime is fine.
