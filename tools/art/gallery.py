#!/usr/bin/env python3
"""Draws the texture overview of the README: python3 tools/art/gallery.py. Run build_assets.py first."""
import sys
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from art import equipment, palette
from art.parts import COMPONENTS
from gen import ids
from gen.generator import ALLOYS, ELEMENTS, ROOT

TEXTURES = ROOT / 'common/src/generated/resources/assets/atomworks/textures'
OUT = ROOT / 'docs/images/textures'
SCALE, COLUMNS, GAP = 4, 13, 8
BACK, SLOT = (43, 46, 54), (139, 139, 139)
# Average color of the rock behind an ore, the textures of the game are not part of this repository.
ROCKS = {'stone': (125, 125, 125), 'deepslate': (80, 80, 83), 'netherrack': (97, 38, 38), 'end_stone': (219, 222, 158)}


def groups():
    metals = [e['id'] for e in ELEMENTS if e['kind'] == 'metal'] + [a['id'] for a in ALLOYS]
    crystals = [ids.crystal_id(e) for e in ELEMENTS if e['kind'] == 'crystal']
    traps = [e['id'] + '_ion_trap' for e in ELEMENTS if e['kind'] == 'trapped']
    yield 'ingots', ['item/%s_ingot' % id for id in metals]
    yield 'nuggets', ['item/%s_nugget' % id for id in metals]
    yield 'plates', ['item/%s_plate' % id for id in metals]
    yield 'minerals', ['item/' + id for id in [*palette.MINERALS, *crystals]]
    yield 'blocks', ['block/' + id for e in ELEMENTS for id in ids.element_blocks(e)] + ['block/' + id for a in ALLOYS for id in ids.alloy_blocks(a)]
    yield 'ores', ['block/ore/' + p.stem for p in sorted((TEXTURES / 'block/ore').glob('*.png'))]
    yield 'equipment', ['item/' + id for id in equipment.SPRITES]
    yield 'components', ['item/' + id for id in COMPONENTS]
    yield 'ion_traps', ['item/' + id for id in traps]


def rock(name):
    mineral = name.rsplit('/', 1)[-1]
    host = 'deepslate' if mineral.endswith('_deepslate') else 'netherrack' if mineral in ('cinnabar', 'native_sulfur') else 'end_stone' if mineral == 'iridosmine' else 'stone'
    return ROCKS[host]


def sheet(names):
    size = 16 * SCALE
    columns = min(COLUMNS, len(names))
    image = Image.new('RGB', (columns * (size + GAP) + GAP, -(-len(names) // columns) * (size + GAP) + GAP), BACK)
    for i, name in enumerate(names):
        tile = Image.new('RGBA', (16, 16), (*(rock(name) if '/ore/' in name else SLOT), 255))
        tile.alpha_composite(Image.open(TEXTURES / (name + '.png')).convert('RGBA').crop((0, 0, 16, 16)))
        image.paste(tile.convert('RGB').resize((size, size), Image.NEAREST), (GAP + i % columns * (size + GAP), GAP + i // columns * (size + GAP)))
    return image


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for group, names in groups():
        found = [name for name in names if (TEXTURES / (name + '.png')).exists()]
        sheet(found).save(OUT / (group + '.png'), optimize=True)
        print('%-12s %3d textures' % (group, len(found)))


if __name__ == '__main__':
    main()
