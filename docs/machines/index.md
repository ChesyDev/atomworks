# How machines work

All machines follow the same few rules. When you know one, you know them all.

![Machines of Atomworks](/pictures/machines.jpg)

## Rotation

Machines take Create rotation at their shaft. Recipe times on this wiki are for 64 RPM. At 128 RPM a machine is twice as fast, at 32 RPM half as fast. The stress it needs grows with the speed too. Some recipes need a minimum speed.

## No menus

You see what is inside a machine.

- Put items in by hand, by belt or by funnel. Fluids come in by pipe or from a Canister.
- Take results out with an empty hand or a funnel.
- Machines that are two blocks tall take pipes, belts and funnels on both halves.

## Heat

Some recipes need heat from below. A burning Blaze Burner is enough for **Heated**. **Super-Heated** needs a Blaze Burner that got a Blaze Cake.

## Catalysts and lenses

A catalyst starts a reaction but is never used up. Put it in like any other item. Sneak and click with an empty hand to get it back. Lenses of the Laser Etcher work the same way.

## When a machine waits

Wear Engineer's Goggles, or a Hazmat Mask, and look at the machine. It shows its contents and the reason why it stands still: missing heat, too little speed, a missing catalyst or a full output.

A Comparator reads some of them.

| Block | Signal |
| --- | --- |
| Atmospheric Intake, Distillation Tray | How full the tank is |
| Accumulator | How full it is |
| Collision Chamber | How far the beam is |
| Fission Core, Reactor Controller | Temperature, 15 is the melting point |
| Cryogenic Tank, Breeding Blanket | How full it is |
| Spent Fuel Rack | Number of cold rods |

## All machines

| Machine | What it does |
| --- | --- |
| <ItemSlot id="atomworks:atmospheric_intake" /> [Atmospheric Intake](./atmospheric-intake) | Collects air, seawater or gas from vents |
| <ItemSlot id="atomworks:cryocooler" /> [Cryocooler](./cryocooler) | Turns gases into cold liquids |
| <ItemSlot id="atomworks:distillation_base" /> [Distillation Column](./distillation-column) | Splits a fluid into up to six parts, one per tray |
| <ItemSlot id="atomworks:electrolyzer" /> [Electrolyzer](./electrolyzer) | Splits water, brine and salts with electricity |
| <ItemSlot id="atomworks:chemical_reactor" /> [Chemical Reactor](./chemical-reactor) | Turns up to three items and three fluids into something new |
| <ItemSlot id="atomworks:centrifuge" /> [Centrifuge](./centrifuge) | Splits items and slurries by weight |
| <ItemSlot id="atomworks:arc_furnace" /> [Arc Furnace](./arc-furnace) | Melts tough metals and alloys |
| <ItemSlot id="atomworks:crystal_puller" /> [Crystal Puller](./crystal-puller) | Grows silicon, ruby and other crystals |
| <ItemSlot id="atomworks:laser_etcher" /> [Laser Etcher](./laser-etcher) | Etches wafers into circuits and solar cells |
| <ItemSlot id="atomworks:collision_chamber" /> [Particle accelerator](./particle-accelerator) | Makes elements 100 to 118 |

Generators and reactors are in the [power section](/power/).
