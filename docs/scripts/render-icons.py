#!/usr/bin/env python3
"""Renders the inventory icons of everything that has a 3D item model into docs/public/icons/.

python docs/scripts/render-icons.py: draw every icon again
python docs/scripts/render-icons.py arc_furnace canister: only these

Flat items need no render, scripts/sync-data.mjs copies their texture. The drawing is done by tools/art/preview.py,
which reads the models from this repository and the Create and Minecraft jars from the Gradle cache.
Needs numpy and Pillow.
"""
import json
import sys
from pathlib import Path

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools/art'))

import preview  # noqa: E402

MODELS = ROOT / 'common/src/generated/resources/assets/atomworks/models/item'
OUT = ROOT / 'docs/public/icons'
SIZE = 96
SAMPLES = 3


def icon(id):
    model = 'atomworks:item/' + id
    display = {**preview.BLOCK_DISPLAY, **preview.load_model(model)['display']}['gui']
    matrix = np.eye(3)
    for axis, degrees in zip('xyz', display.get('rotation', [0, 0, 0])):
        matrix = matrix @ preview.rotation_matrix(axis, degrees)
    matrix = matrix @ np.diag(display.get('scale', [1, 1, 1]))
    move = display.get('translation', [0, 0, 0])
    side = SIZE * SAMPLES
    scene = preview.gui_shaded(preview.place([model]), matrix)
    color, alpha = preview.draw(scene, matrix, side / 16, (side, side), (-move[0], -move[1]))
    color, alpha = (part.reshape(SIZE, SAMPLES, SIZE, SAMPLES, -1).mean(axis=(1, 3)) for part in (color, alpha))
    color = color / np.maximum(alpha, 1e-6)
    return Image.fromarray(np.clip(np.dstack([color, alpha * 255]) + 0.5, 0, 255).astype(np.uint8), 'RGBA')


def main():
    wanted = set(sys.argv[1:])
    OUT.mkdir(parents=True, exist_ok=True)
    count = 0
    for file in sorted(MODELS.glob('*.json')):
        if wanted and file.stem not in wanted or 'layer0' in json.loads(file.read_text()).get('textures', {}):
            continue
        icon(file.stem).save(OUT / (file.stem + '.png'), optimize=True)
        count += 1
    print('Rendered %d icons to %s' % (count, OUT.relative_to(ROOT)))


if __name__ == '__main__':
    main()
