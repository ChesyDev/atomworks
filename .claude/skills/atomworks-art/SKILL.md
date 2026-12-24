---
name: atomworks-art
description: Make or change models and textures of Create Atomworks. Use for new machines, blocks, items, fluids, icons or any "better texture" request in this repository.
---

# Atomworks art

All models and textures are drawn by Python code, nothing is painted by hand and nothing is copied from Create or Minecraft.

1. Read `tools/art/STYLE.md`. It has the materials, sizes, shapes, a full example and the checklist.
2. Flat textures: read the `minecraft-textures` skill first. The code is in `tools/art`:
   `pixels.py` (ingots, nuggets, plates, minerals, crystals and storage blocks), `pixels_items.py` (tools, armour icons and components), `palette.py` (body and shadow colour of every metal, crystal and mineral, change colours only here), `ores.py` (maps of the ores), `plates.py` (which metal gets which block), `gems.py` and `sprites.py` (outline and shapes of components), `parts.py` (components), `blocks.py` (casings, tiles, lamps).
   Machines: write `tools/content/<id>.py` with `art.model.Machine`, look at `tools/content/centrifuge.py`.
3. Build with `python3 tools/build_assets.py <module>`. A printed `WARNING` means flicker or a hole in the model, fix it.
4. Look at the result: `python3 tools/art/preview.py <id> -v all -b day -o preview.png` for models, `check_textures.py --sheet` of the `minecraft-textures` skill for flat ones. Open the image, criticise it, improve, repeat.
5. Check it in the real game: `tools/dev/client.sh neoforge`, then `node tools/dev/scenes.mjs 25599 shots <scene>`.

Rules that make the look: light from the top left, 16 pixels per block, small hue shifted palettes, clear silhouette first, brass and copper accents next to steel, one glow colour per machine, no noise per pixel.
