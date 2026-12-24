---
name: atomworks-art
description: Make or change models and textures of Create Atomworks. Use for new machines, blocks, items, fluids, icons or any "better texture" request in this repository.
---

# Atomworks art

All models and textures are drawn by Python code, nothing is painted by hand and nothing is copied from Create or Minecraft.

1. Read `tools/art/STYLE.md`. It has the materials, sizes, shapes, a full example and the checklist.
2. Machines: write `tools/content/<id>.py` with `art.model.Machine`, look at `tools/content/centrifuge.py`.
   Flat items: draw with `art.shapes.Shape` or `art.core.Canvas` and a hue shifted `core.ramp`, look at `tools/content/component_items.py` and `element_items.py`.
3. Build with `python3 tools/build_assets.py <module>`. A printed `WARNING` means flicker or a hole in the model, fix it.
4. Look at the result: `python3 tools/art/preview.py <id> -v all -b day -o preview.png` for models, `core.contact_sheet` for items. Open the image, criticise it, improve, repeat.
5. Check it in the real game: `tools/dev/client.sh neoforge`, then `node tools/dev/scenes.mjs 25599 shots <scene>`.

Rules that make the look: light from the top left, 16 pixels per block, small hue shifted palettes, clear silhouette first, brass and copper accents next to steel, one glow colour per machine, no noise per pixel.
