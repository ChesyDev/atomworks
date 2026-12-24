#!/usr/bin/env python3
"""Draws block models the way the game does.

python3 tools/art/preview.py <model> [<model> ...] -o out.png

A model is a full id like atomworks:block/centrifuge/block or a short machine name like centrifuge,
which means its item model. Placement is optional and in pixels, 16 pixels are one block:
    atomworks:block/centrifuge/rotor@0,4,0        moved up by 4 pixels
    atomworks:block/centrifuge/rotor~y30          turned by 30 degrees around the block center
    atomworks:block/centrifuge/rotor~y30@16,0,0   turned first, then moved

Views: iso iso2 iso3 iso4 game high front back left right top bottom below below2 item. Pick them with --views.
Assets are read from this repo, then from the Create and Minecraft jars in the Gradle cache.
Set ATOMWORKS_ASSETS to a list of folders with an assets directory to add more sources.
"""
import argparse
import io
import json
import math
import os
import re
import sys
import zipfile
from functools import lru_cache
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
NORMAL = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
CORNERS = {
    'down': ((0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)),
    'up': ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)),
    'north': ((1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)),
    'south': ((0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)),
    'west': ((0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)),
    'east': ((1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)),
}
VIEWS = {
    'iso': (30, 225), 'iso2': (30, 45), 'iso3': (30, 135), 'iso4': (30, 315),
    'front': (0, 180), 'back': (0, 0), 'left': (0, 270), 'right': (0, 90),
    'game': (24, 222), 'top': (90, 180), 'bottom': (-90, 180), 'below': (-30, 225), 'below2': (-30, 45), 'high': (55, 225),
}
BACKGROUND = (0x4c, 0x51, 0x5e)
BLOCK_DISPLAY = {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}}


@lru_cache(None)
def _sources():
    folders = [Path(p) for p in os.environ.get('ATOMWORKS_ASSETS', '').split(os.pathsep) if p]
    for loader in ('common', 'neoforge', 'fabric'):
        for kind in ('generated', 'main'):
            folders.append(ROOT / loader / 'src' / kind / 'resources')
    cache = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle')) / 'caches'
    create = [p for p in cache.glob('modules-2/files-2.1/com.simibubi.create/*/*/*/*.jar') if 'sources' not in p.name]
    create.sort(key=lambda p: ('1.21.1' not in str(p), len(p.name)))
    jars = create[:1] + sorted(cache.glob('fabric-loom/1.21.1/minecraft-client.jar'))
    return folders, [zipfile.ZipFile(p) for p in jars]


def read_asset(ns, path):
    folders, jars = _sources()
    name = 'assets/%s/%s' % (ns, path)
    for folder in folders:
        if (folder / name).is_file():
            return (folder / name).read_bytes()
    for jar in jars:
        try:
            return jar.read(name)
        except KeyError:
            continue
    return None


def split_id(id):
    return id.split(':', 1) if ':' in id else ['minecraft', id]


@lru_cache(None)
def load_model(id):
    ns, path = split_id(id)
    raw = read_asset(ns, 'models/%s.json' % path)
    if raw is None:
        if path in ('builtin/generated', 'builtin/entity', 'block/block', 'item/generated'):
            return {'textures': {}, 'elements': None, 'display': {}, 'render_type': None}
        raise SystemExit('model not found: ' + id)
    data = json.loads(raw)
    parent = data.get('parent')
    base = load_model(':'.join(split_id(parent))) if parent else {'textures': {}, 'elements': None, 'display': {}, 'render_type': None}
    return {
        'textures': {**base['textures'], **{k: v if isinstance(v, str) else v.get('sprite', '') for k, v in data.get('textures', {}).items()}},
        'elements': data.get('elements') or base['elements'],
        'display': {**base['display'], **data.get('display', {})},
        'render_type': data.get('render_type', base['render_type']),
    }


@lru_cache(None)
def load_texture(id):
    ns, path = split_id(id)
    raw = read_asset(ns, 'textures/%s.png' % path)
    if raw is None:
        if ns == 'atomworks':
            print('missing texture ' + id, file=sys.stderr)
            tile = np.array([[(248, 0, 248, 255), (0, 0, 0, 255)], [(0, 0, 0, 255), (248, 0, 248, 255)]], dtype=float)
            return np.kron(tile, np.ones((8, 8, 1)))
        return np.tile(np.array([150, 150, 150, 255], dtype=float), (16, 16, 1))
    image = np.array(Image.open(io.BytesIO(raw)).convert('RGBA'), dtype=float)
    h, w = image.shape[:2]
    if h > w and read_asset(ns, 'textures/%s.png.mcmeta' % path) is not None:
        image = image[:w]
    return image


def default_uv(face, a, b):
    return {
        'down': [a[0], 16 - b[2], b[0], 16 - a[2]], 'up': [a[0], a[2], b[0], b[2]],
        'north': [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]], 'south': [a[0], 16 - b[1], b[0], 16 - a[1]],
        'west': [a[2], 16 - b[1], b[2], 16 - a[1]], 'east': [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]],
    }[face]


def rotation_matrix(axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return np.array({
        'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]],
    }[axis])


def element_transform(rotation):
    """Returns matrix and origin of an element rotation, the same maths as FaceBakery."""
    if not rotation or not rotation.get('angle'):
        return np.eye(3), np.zeros(3)
    m = rotation_matrix(rotation['axis'], rotation['angle'])
    if rotation.get('rescale'):
        scale = np.full(3, 1 / math.cos(math.radians(abs(rotation['angle']))))
        scale['xyz'.index(rotation['axis'])] = 1
        m = np.diag(scale) @ m
    return m, np.array(rotation.get('origin', [8, 8, 8]), dtype=float)


def nearest_face(normal):
    best, result = -9, 'up'
    for name, n in NORMAL.items():
        d = float(np.dot(normal, n))
        if d > best + 1e-6:
            best, result = d, name
    return result


def quads(id):
    """All faces of a model as (four corners, four uvs in pixels, texture, shade, layer)."""
    model = load_model(id)
    ns = split_id(id)[0]
    layer = (model['render_type'] or ('solid' if ns == 'atomworks' else 'cutout')).split(':')[-1]
    result = []
    for e in model['elements'] or ():
        a, b = np.array(e['from'], dtype=float), np.array(e['to'], dtype=float)
        matrix, origin = element_transform(e.get('rotation'))
        light = e.get('neoforge_data', e.get('forge_data', {})).get('block_light', 0)
        for face, f in e['faces'].items():
            name = f['texture']
            seen = 0
            while name.startswith('#') and seen < 9:
                name = model['textures'].get(name[1:], 'atomworks:missing')
                seen += 1
            texture = load_texture(':'.join(split_id(name)))
            h, w = texture.shape[:2]
            points = np.array([[b[i] if c[i] else a[i] for i in range(3)] for c in CORNERS[face]])
            points = (points - origin) @ matrix.T + origin
            u0, v0, u1, v1 = f.get('uv') or default_uv(face, a, b)
            ring = [(u0, v0), (u0, v1), (u1, v1), (u1, v0)]
            shift = f.get('rotation', 0) // 90
            uv = np.array([ring[(i + shift) % 4] for i in range(4)]) * (w / 16, h / 16)
            normal = matrix @ np.array(NORMAL[face], dtype=float)
            shade = None if e.get('shade') is False else 0
            glow = max(light, f.get('neoforge_data', {}).get('block_light', 0)) >= 12
            result.append((points, uv, texture, shade, glow, normal, layer))
    return result


def parse(spec):
    """Splits id~y30@x,y,z into id, matrix and offset."""
    match = re.match(r'^([^~@]+)((?:~[xyz]-?[\d.]+)*)(?:@(-?[\d.]+),(-?[\d.]+),(-?[\d.]+))?$', spec)
    if not match:
        raise SystemExit('can not read ' + spec)
    id, turns, x, y, z = match.groups()
    if '/' not in id:
        ns, name = split_id(id) if ':' in id else ('atomworks', id)
        id = '%s:block/%s/item' % (ns, name)
        if read_asset(ns, 'models/block/%s/item.json' % name) is None:
            id = '%s:block/%s' % (ns, name)
    if ':' not in id:
        id = 'atomworks:' + id
    m = np.eye(3)
    for turn in filter(None, turns.split('~')):
        m = rotation_matrix(turn[0], float(turn[1:])) @ m
    return id, m, np.array([float(v or 0) for v in (x, y, z)])


def place(specs):
    """Scene quads with all placements applied. Points are relative to the center of the first block."""
    scene = []
    for spec in specs:
        id, m, offset = parse(spec)
        for points, uv, texture, shade, glow, normal, layer in quads(id):
            points = (points - 8) @ m.T + offset
            normal = m @ normal
            if shade is not None:
                shade = SHADE[nearest_face(normal)]
            scene.append((points, uv, texture, 1.0 if shade is None else shade, glow, layer, normal))
    return scene


def _gui_lights():
    turn = lambda y, x: rotation_matrix('y', math.degrees(y)) @ rotation_matrix('x', math.degrees(x))
    m = turn(1.0821041, 3.2375858) @ turn(-math.pi / 8, math.pi * 3 / 4)
    return [m @ (np.array(v) / np.linalg.norm(v)) for v in ((0.2, 1.0, -0.7), (-0.2, 1.0, 0.7))]


def gui_shaded(scene, matrix):
    """Replaces the world shading by the two lights that Minecraft uses for block items."""
    lights = _gui_lights()
    result = []
    for q in scene:
        n = matrix @ q[6]
        n = n / np.linalg.norm(n)
        light = min(1.0, 0.4 + 0.6 * sum(max(0.0, float(np.dot(v, n))) for v in lights))
        result.append(q[:3] + (light, False) + q[5:])
    return result


def camera(pitch, yaw):
    """Same rotation order as the gui transform of an item model."""
    return rotation_matrix('x', pitch) @ rotation_matrix('y', yaw)


def draw(scene, matrix, scale, size, center, background=None, light=1.0):
    """Orthographic z buffer rasterizer, one affine map per quad."""
    w, h = size
    color = np.zeros((h, w, 3))
    if background is not None:
        color[:] = background
    alpha = np.zeros((h, w))
    depth = np.full((h, w), -1e9)
    late = []
    order = [(q, q[0] @ matrix.T) for q in scene]
    for q, p in order:
        if q[5] == 'translucent':
            late.append((float(p[:, 2].mean()), q, p))
        else:
            _quad(q, p, scale, center, color, alpha, depth, light)
    for _, q, p in sorted(late, key=lambda item: item[0]):
        _quad(q, p, scale, center, color, alpha, depth, light)
    return color, alpha


def _quad(q, p, scale, center, color, alpha, depth, light):
    _, uv, texture, shade, glow, layer, _ = q
    h, w = alpha.shape
    sx = (p[:, 0] - center[0]) * scale + w / 2
    sy = h / 2 - (p[:, 1] - center[1]) * scale
    ax, ay = sx[1] - sx[0], sy[1] - sy[0]
    bx, by = sx[3] - sx[0], sy[3] - sy[0]
    det = ax * by - ay * bx
    if det > -1e-6:
        return
    x0, x1 = max(0, int(math.floor(sx.min()))), min(w, int(math.ceil(sx.max())) + 1)
    y0, y1 = max(0, int(math.floor(sy.min()))), min(h, int(math.ceil(sy.max())) + 1)
    if x0 >= x1 or y0 >= y1:
        return
    gx, gy = np.meshgrid(np.arange(x0, x1) + 0.5 - sx[0], np.arange(y0, y1) + 0.5 - sy[0])
    s = (gx * by - gy * bx) / det
    t = (gy * ax - gx * ay) / det
    e = 1e-9
    inside = (s >= -e) & (s < 1 - e) & (t >= -e) & (t < 1 - e)
    if not inside.any():
        return
    z = p[0, 2] + s * (p[1, 2] - p[0, 2]) + t * (p[3, 2] - p[0, 2])
    area = depth[y0:y1, x0:x1]
    inside &= z >= area - 1e-6
    th, tw = texture.shape[:2]
    u = uv[0, 0] + s * (uv[1, 0] - uv[0, 0]) + t * (uv[3, 0] - uv[0, 0])
    v = uv[0, 1] + s * (uv[1, 1] - uv[0, 1]) + t * (uv[3, 1] - uv[0, 1])
    iu = np.clip(np.floor(u + (uv[:, 0].mean() - u) * 1e-4), 0, tw - 1).astype(int)
    iv = np.clip(np.floor(v + (uv[:, 1].mean() - v) * 1e-4), 0, th - 1).astype(int)
    texel = texture[iv, iu]
    a = texel[..., 3] / 255
    if layer == 'cutout' or layer == 'cutout_mipped':
        inside &= a >= 0.1
        a = np.ones_like(a)
    elif layer != 'translucent':
        a = np.ones_like(a)
    else:
        inside &= a > 0.003
    if not inside.any():
        return
    factor = 1.0 if glow else shade * light
    rgb = texel[..., :3] * factor
    block = color[y0:y1, x0:x1]
    mask = inside[..., None]
    block[:] = np.where(mask, block * (1 - a[..., None]) + rgb * a[..., None], block)
    cover = alpha[y0:y1, x0:x1]
    cover[:] = np.where(inside, cover + (1 - cover) * a, cover)
    area[:] = np.where(inside, z, area)


def bounds(scene, matrix):
    points = np.concatenate([q[0] for q in scene]) @ matrix.T
    return points.min(axis=0), points.max(axis=0)


def backdrop(w, h, style='slate'):
    ramp = np.linspace(1.12, 0.82, h)[:, None, None]
    image = np.array(BACKGROUND, dtype=float)[None, None] * np.repeat(ramp, w, axis=1)
    if style == 'day':
        image[:] = (176, 206, 255)
        image[int(h * 0.42):] = (82, 108, 48)
    return np.clip(image, 0, 255)


def view_image(scene, name, scale, samples=2, pad=14, style='slate'):
    matrix = camera(*VIEWS[name])
    low, high = bounds(scene, matrix)
    w, h = (int(math.ceil((high[i] - low[i]) * scale)) + pad * 2 for i in (0, 1))
    big = (w * samples, h * samples)
    color, _ = draw(scene, matrix, scale * samples, big, (low + high) / 2, backdrop(*big, style))
    small = color.reshape(h, samples, w, samples, 3).mean(axis=(1, 3))
    return Image.fromarray(np.clip(small + 0.5, 0, 255).astype(np.uint8))


def item_image(specs, pixels=64, zoom=5):
    """The gui icon at gui scale 4, drawn with the gui display transform of the first model."""
    id = parse(specs[0])[0]
    display = {**BLOCK_DISPLAY, **load_model(id)['display']}.get('gui')
    rx, ry, rz = display.get('rotation', [0, 0, 0])
    matrix = rotation_matrix('x', rx) @ rotation_matrix('y', ry) @ rotation_matrix('z', rz)
    matrix = matrix @ np.diag(display.get('scale', [1, 1, 1]))
    move = display.get('translation', [0, 0, 0])
    samples = 3
    size = pixels * samples
    slot = np.zeros((size, size, 3))
    slot[:] = (139, 139, 139)
    color, _ = draw(gui_shaded(place(specs), matrix), matrix, size / 16, (size, size), (-move[0], -move[1]), slot)
    small = color.reshape(pixels, samples, pixels, samples, 3).mean(axis=(1, 3))
    icon = Image.fromarray(np.clip(small + 0.5, 0, 255).astype(np.uint8))
    board = Image.new('RGB', (pixels * zoom, pixels * zoom + pixels + 8), BACKGROUND)
    board.paste(icon.resize((pixels * zoom, pixels * zoom), Image.NEAREST), (0, 0))
    board.paste(icon, (0, pixels * zoom + 8))
    board.paste(icon.resize((pixels // 2, pixels // 2), Image.BOX), (pixels + 8, pixels * zoom + 8))
    return board


def render(specs, out, views=('iso', 'iso2', 'front'), scale=None, columns=None, title=None, style='slate'):
    """Draws one image with all wanted views. Specs use the same syntax as the command line."""
    specs = [specs] if isinstance(specs, str) else list(specs)
    scene = place(specs)
    if not scene:
        raise SystemExit('nothing to draw')
    if scale is None:
        low, high = bounds(scene, camera(*VIEWS['iso']))
        scale = max(4, min(22, int(480 / max(high[0] - low[0], (high[1] - low[1])))))
    panels = [(v, item_image(specs) if v == 'item' else view_image(scene, v, scale, style=style)) for v in views]
    columns = columns or len(panels)
    rows = [panels[i:i + columns] for i in range(0, len(panels), columns)]
    label, gap = 14, 6
    width = max(sum(im.width + gap for _, im in row) for row in rows) + gap
    height = sum(max(im.height for _, im in row) + label + gap for row in rows) + gap
    sheet = Image.new('RGB', (width, height), (34, 36, 43))
    pen = ImageDraw.Draw(sheet)
    y = gap
    for row in rows:
        x, tall = gap, max(im.height for _, im in row)
        for name, im in row:
            pen.text((x + 2, y), name if title is None else title + ' ' + name, fill=(190, 194, 205))
            sheet.paste(im, (x, y + label))
            x += im.width + gap
        y += tall + label + gap
    Path(out).parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    return sheet.size


def texture_sheet(id, out, scale=10):
    """Enlarged texture on a checkerboard."""
    texture = load_texture(id if ':' in id else 'atomworks:' + id).astype(np.uint8)
    im = Image.fromarray(texture, 'RGBA')
    im = im.resize((im.width * scale, im.height * scale), Image.NEAREST)
    yy, xx = np.mgrid[0:im.height, 0:im.width]
    board = np.where(((xx // 8 + yy // 8) % 2)[..., None], 88, 72).astype(np.uint8)
    back = Image.fromarray(np.dstack([np.repeat(board, 3, axis=2), np.full(board.shape, 255, np.uint8)]), 'RGBA')
    back.alpha_composite(im)
    back.convert('RGB').save(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('models', nargs='+')
    parser.add_argument('-o', '--out', required=True)
    parser.add_argument('-v', '--views', default='iso,iso2,front', help='comma separated, all for every useful view')
    parser.add_argument('-s', '--scale', type=int, help='screen pixels per texture pixel')
    parser.add_argument('-c', '--columns', type=int)
    parser.add_argument('-b', '--back', default='slate', choices=('slate', 'day'), help='day shows sky and grass, good to judge glass')
    parser.add_argument('-t', '--texture', action='store_true', help='show textures instead of models')
    args = parser.parse_args()
    if args.texture:
        texture_sheet(args.models[0], args.out, args.scale or 10)
        return
    views = args.views.split(',')
    if args.views == 'all':
        views = ['iso', 'iso2', 'front', 'below', 'top', 'item']
        args.columns = args.columns or 3
    print('%s %dx%d' % ((args.out,) + render(args.models, args.out, views, args.scale, args.columns, style=args.back)))


if __name__ == '__main__':
    main()
