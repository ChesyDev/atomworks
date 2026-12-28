# Particle accelerator

Smash atoms together and make the elements that do not exist in nature. You lay out the ring yourself.

![A particle accelerator ring](/pictures/accelerator.jpg)

## The parts

| Part | Role |
| --- | --- |
| <ItemSlot id="atomworks:ion_injector" label /> | One per ring. Takes the rotation and the projectile |
| <ItemSlot id="atomworks:beam_pipe" label /> | Guides the particles, straight or around a corner |
| <ItemSlot id="atomworks:superconducting_magnet" label /> | Makes the beam a lot stronger when it is cold. Only straight |
| <ItemSlot id="atomworks:collision_chamber" label /> | One per ring. Holds the target and the ion traps and gives the product |

<div class="aw-recipes">
<RecipeCard id="crafting/ion_injector" />
<RecipeCard id="crafting/beam_pipe" />
<RecipeCard id="crafting/superconducting_magnet" />
<RecipeCard id="mechanical_crafting/collision_chamber" />
</div>

## Build the ring

1. Lay a closed ring on one level. It needs {{ beam.minLength }} to {{ beam.maxLength }} blocks. Pipes connect by themselves.
2. Put one Ion Injector and one Collision Chamber into it.
3. Replace straight pipes by Superconducting Magnets if you like. Fill them with Liquid Helium through a pipe at the top or the bottom. Magnets that touch share it.
4. Give the injector rotation at its back.

Goggles on the injector show how long the ring is, how strong the beam can get, and where the ring is open.

## Make an element

1. Put the target into the Collision Chamber.
2. Put the projectile into the Ion Injector. It is a dust or a gas.
3. Elements from 100 on fall apart at once. Put Empty Ion Traps into the chamber too, one catches the atom.
4. The beam gets stronger until it has enough energy. Then it hits the target.

Every try uses up the target and the projectile. The trap is only used up when it catches an atom.

<div class="aw-recipes">
<RecipeCard id="laser_etching/empty_ion_trap" />
<RecipeCard id="crafting/empty_ion_trap" />
</div>

## How strong is my ring?

<BeamCalculator />

The beam grows with the speed. At {{ beam.fullSpeed }} RPM every block of the ring gives {{ beam.perBlock }} MeV and every cold magnet {{ beam.perMagnet }} MeV more. A ring that is just strong enough needs 20 seconds for one try, a stronger one is faster.

## All collisions

Click a heading to sort.

<EnergyTable type="collision" />

## What to do with the atoms

They count as samples for the [element wall](/guide/handbook#element-display). In a [Radioisotope Generator](/power/#radioisotope-generator) they give a lot of power for a short time, and turn into the next lighter element.

<script setup>
import { data } from '../.vitepress/theme/atomworks'
const { beam } = data.rules
</script>
