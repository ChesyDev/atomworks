---
name: minecraft-block-textures
description: Draw or fix 16x16 Minecraft block textures that look like they belong in the game. Use for storage blocks, ores, casings, tiles, lamps and any request such as "better block texture", "texture looks confusing", "too noisy" or "make it look vanilla".
---

# Minecraft block textures

Based on the Minecraft Style Guide of the Blockbench wiki (https://www.blockbench.net/wiki/guides/minecraft-style-guide) and on numbers measured from the block textures of the game.

## The main idea

A block is seen next to twenty others, often from 10 blocks away. It must read in one second. So: one idea per block, few colours, low contrast, big calm areas. Detail that nobody can name is noise, remove it.

Ask before you draw: "What single thing tells the player what this is?" The colour, a symbol, or one clear shape. Draw that, and nothing that competes with it.

## Limits measured from the game

`scripts/check_blocks.py` checks them. L is OKLab lightness from 0 to 1. "Range" is the distance between the 5th and the 95th percentile, "step" is the average colour distance of neighbour pixels.

| Kind | Colours | L range | Step | Examples in the game |
|---|---|---|---|---|
| Metal and storage blocks | 5 to 12 | up to 0.30 | up to 0.065 | iron 0.18, gold 0.28, copper 0.19, netherite 0.22 |
| Crystals and raw blocks | 5 to 8 | up to 0.40 | up to 0.10 | amethyst 0.30, raw iron 0.40 |
| Ores, stone included | 9 to 16 | up to 0.45 | up to 0.105 | iron ore 0.27, diamond ore 0.34 |
| Tiles, bricks | 4 to 10 | up to 0.30 | up to 0.065 | quartz 0.07, Create industrial iron 0.23 |
| Casings with a frame | 5 to 18 | up to 0.50 | up to 0.085 | Create andesite casing 0.30, brass casing 0.68 |

Ore clusters cover 20 to 38 % of the face. The stone must stay the main thing.

## How to draw

1. **Colour ramp.** Start with the midtone, add one shadow and one highlight, then at most two more on each side. Shift the hue a little: shadows to blue, highlights to yellow. Keep the steps even.
2. **Big shapes first.** Fill the face with the midtone. Add the one shape that carries the idea with two or three shades. Look at it at 1:1 size. If it does not read now, more shading will not help.
3. **Light comes from the top left.** Top and left edges are one step lighter, bottom and right edges one step darker. One pixel wide is enough.
4. **Material.** Metal: flat areas, thin bevel, one soft diagonal shine. Polished metal: fewer and brighter shine pixels. Crystal: large flat facets, one light edge each. Stone: small soft clusters. Glow: bright core, one softer ring, dark surroundings.
5. **Tile it.** Look at a 3 by 3 wall. No line, dot or bright spot may jump out as a grid, except a wanted panel edge.
6. **Put it next to its family.** Blocks of one family share the same layout and differ in colour and in one mark. Blocks of different families differ in the layout.

## Mistakes to look for

- **Noise:** single pixels that belong to nothing. Join them to a cluster or delete them.
- **Too much contrast:** black lines inside a light block. Use a shade two steps darker than the midtone instead of black.
- **Pillow shading:** dark ring outside, bright middle. Shade by the light direction instead.
- **Banding:** stripes that go from dark to light next to each other.
- **Fake 3D:** ingots, pipes or jars painted on a flat face. They turn into random lines on a wall. If it needs depth, build it in the model.
- **Pattern soup:** more than one pattern on a face.
- **Same look, other colour only:** 60 grey metals need a mark, colour alone is not enough.

## Check

```bash
python3 .claude/skills/minecraft-block-textures/scripts/check_blocks.py metal common/src/generated/resources/assets/atomworks/textures/block/*_block.png --sheet walls.png
```

Kinds: `metal`, `crystal`, `ore` (give the overlay, stone is added), `tile`, `casing`. It prints every value outside the limits. `--sheet` draws each block alone and as a 3 by 3 wall. Always open the sheet and judge it by eye too, the numbers only catch the worst cases. Then check in the real game, see the `atomworks-art` skill.
