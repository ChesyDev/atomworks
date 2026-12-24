#!/usr/bin/env python3
"""Shows how popular mods draw the same thing, next to your own texture. The files are only for looking, never copy them into a mod.

references.py fetch <folder> [modrinth names]          downloads the mods and unpacks their item and block textures
references.py sheet <folder> <out.png> <label=paths>   draws one row per label, paths are globs like mekanism/item/ingot_* or absolute files
"""
import glob
import io
import json
import re
import sys
import urllib.request
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

MODS = ('create', 'mekanism', 'modern-industrialization', 'techreborn', 'immersiveengineering', 'gregtechceu-modern', 'oritech', 'ae2', 'create-new-age', 'powah')
VERSION = '1.21.1'
SCALE, COLUMNS, LABEL = 6, 13, 120


def get(url):
    request = urllib.request.Request(url, headers={'User-Agent': 'texture-reference/1.0'})
    with urllib.request.urlopen(request, timeout=60) as answer:
        return answer.read()


def fetch(folder, mod):
    versions = json.loads(get('https://api.modrinth.com/v2/project/%s/version' % mod))
    version = next((v for v in versions if VERSION in v['game_versions']), versions[0])
    file = next((f for f in version['files'] if f['primary']), version['files'][0])
    count = 0
    with zipfile.ZipFile(io.BytesIO(get(file['url']))) as jar:
        for name in jar.namelist():
            match = re.fullmatch(r'assets/[a-z0-9_.-]+/textures/(item|block)/([\w/.-]+)\.png', name)
            if match and '..' not in name:
                path = folder / mod / match[1] / (match[2].replace('/', '__') + '.png')
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(jar.read(name))
                count += 1
    return '%s: %d textures from %s' % (mod, count, file['filename'])


def sheet(folder, out, rows):
    from PIL import Image, ImageDraw
    cell, lines = 16 * SCALE + 4, []
    for row in rows:
        label, paths = row.split('=', 1)
        files = [f for p in paths.split(',') for f in sorted(glob.glob(p if p.startswith('/') else str(folder / p) + ('' if p.endswith('.png') else '.png')))]
        lines += [(label if i == 0 else '', files[i:i + COLUMNS]) for i in range(0, max(1, len(files)), COLUMNS)]
    image = Image.new('RGB', (LABEL + COLUMNS * cell, len(lines) * (cell + 11)), (46, 50, 58))
    draw = ImageDraw.Draw(image)
    for y, (label, files) in enumerate(lines):
        top = y * (cell + 11) + 4
        draw.text((4, top + cell // 2), label, fill=(240, 240, 245))
        for x, file in enumerate(files):
            sprite = Image.open(file).convert('RGBA')
            sprite = sprite.crop((0, 0, sprite.width, sprite.width))
            slot = Image.new('RGBA', sprite.size, (139, 139, 139, 255))
            slot.alpha_composite(sprite)
            image.paste(slot.convert('RGB').resize((16 * SCALE,) * 2, Image.NEAREST), (LABEL + x * cell, top))
            draw.text((LABEL + x * cell, top + 16 * SCALE), Path(file).stem.split('__')[-1][:16], fill=(170, 175, 185))
    image.save(out)
    print(out, image.size)


if __name__ == '__main__':
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    command, folder = sys.argv[1], Path(sys.argv[2])
    if command == 'fetch':
        with ThreadPoolExecutor(4) as pool:
            for line in pool.map(lambda mod: fetch(folder, mod), sys.argv[3:] or MODS):
                print(line)
    else:
        sheet(folder, sys.argv[3], sys.argv[4:])
