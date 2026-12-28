import json
import os
import re
import tempfile
from pathlib import Path

from art.core import Canvas

ROOT = Path(__file__).resolve().parents[2]
NS = 'atomworks'
DROPLETS = 81


def load(name):
    return json.loads((ROOT / 'common/src/main/resources/atomworks' / (name + '.json')).read_text())


ELEMENTS = load('elements')
FLUIDS = load('fluids')
MINERALS = load('minerals')
ALLOYS = load('alloys')
ELEMENT = {e['id']: e for e in ELEMENTS}
FLUID = {f['id']: f for f in FLUIDS}
MINERAL = {m['id']: m for m in MINERALS}
ALLOY = {a['id']: a for a in ALLOYS}


# Names of Forge that do not follow the usual folder/material form.
FORGE_NAMES = {'glass_blocks': 'glass', 'glass_blocks/colorless': 'glass/colorless', 'gravels': 'gravel', 'stripped_woods': 'stripped_wood'}
FABRIC_NAMES = {
    'gems/diamond': 'diamonds', 'gems/emerald': 'emeralds', 'gems/quartz': 'quartz', 'glass_blocks/colorless': 'colorless_glass', 'glass_panes/colorless': 'colorless_glass_panes',
    'rods/wooden': 'wood_sticks', 'gravels': 'gravel', 'stripped_woods': 'stripped_wood'}
FABRIC_SUFFIX = {'storage_blocks': 'blocks'}


def fabric_name(id):
    """ingots/tin is tin_ingots on Fabric."""
    if id in FABRIC_NAMES or '/' not in id:
        return FABRIC_NAMES.get(id, id)
    folder, material = id.split('/')
    return '%s_%s' % (material, FABRIC_SUFFIX.get(folder, folder))


def rl(name, ns=NS):
    return name if ':' in name else ns + ':' + name


class Gen:
    """Collects everything one content module produces. Lang and tags are merged over all modules."""

    def __init__(self, module):
        self.module = module
        self.files = {}
        self.langs = {}
        self.tags = {}

    def _put(self, loader, path, payload):
        key = loader + '/src/generated/resources/' + path
        if key in self.files:
            raise ValueError('%s written twice in %s' % (key, self.module))
        self.files[key] = payload

    def json(self, path, obj, loader='common'):
        self._put(loader, path, (json.dumps(obj, indent=2, ensure_ascii=False) + '\n').encode())

    def asset(self, path, obj):
        self.json('assets/%s/%s.json' % (NS, path), obj)

    def data(self, path, obj, ns=NS, loader='common'):
        self.json('data/%s/%s.json' % (ns, path), obj, loader)

    def binary(self, path, payload, loader='common'):
        self._put(loader, path, payload)

    def texture(self, path, canvas, ns=NS):
        self._put('common', 'assets/%s/textures/%s.png' % (ns, path), _png(canvas))

    def animated(self, path, frames, frametime=2, interpolate=False, order=None):
        """Stacks equally sized canvases into a strip and writes the mcmeta next to it."""
        w, h = frames[0].w, frames[0].h
        strip = Canvas(w, h * len(frames))
        for i, frame in enumerate(frames):
            strip.px[i * h:(i + 1) * h] = frame.px
        self.texture(path, strip)
        meta = {'frametime': frametime}
        if interpolate:
            meta['interpolate'] = True
        if order:
            meta['frames'] = order
        if w != h:
            meta['width'], meta['height'] = w, h
        self._put('common', 'assets/%s/textures/%s.png.mcmeta' % (NS, path), (json.dumps({'animation': meta}, indent=2) + '\n').encode())

    def lang(self, key, value):
        self.langs[key] = value

    def name(self, kind, id, value):
        self.lang('%s.%s.%s' % (kind, NS, id), value)

    def flat_item(self, id, *layers, parent='minecraft:item/generated'):
        layers = layers or ('item/' + id,)
        self.asset('models/item/' + id, {'parent': parent, 'textures': {'layer%d' % i: rl(l) for i, l in enumerate(layers)}})

    def block_item(self, id, model=None):
        self.asset('models/item/' + id, {'parent': rl(model or 'block/' + id)})

    def blockstate(self, id, variants):
        self.asset('blockstates/' + id, {'variants': variants})

    def multipart(self, id, parts):
        self.asset('blockstates/' + id, {'multipart': parts})

    def cube_block(self, id, texture=None, name=None):
        """Plain full cube with blockstate, block model, item model and self drop."""
        self.asset('models/block/' + id, {'parent': 'minecraft:block/cube_all', 'textures': {'all': rl(texture or 'block/' + id)}})
        self.blockstate(id, {'': {'model': rl('block/' + id)}})
        self.block_item(id)
        self.drop_self(id)
        if name:
            self.name('block', id, name)

    def drop_self(self, id):
        self.loot(id, [{'item': rl(id)}])

    def drop_tall(self, id):
        """Two blocks tall machines only drop from the lower half."""
        self.data('loot_tables/blocks/' + id, {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': rl(id),
            'conditions': [{'condition': 'minecraft:block_state_property', 'block': rl(id), 'properties': {'half': 'lower'}}]}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}], 'random_sequence': rl('blocks/' + id)})

    def loot(self, block, drops, silk=None):
        pools = []
        for d in drops:
            entry = {'type': 'minecraft:item', 'name': rl(d['item'])}
            functions = []
            if 'min' in d:
                functions.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': d['min'], 'max': d['max']}})
            if d.get('fortune'):
                functions.append({'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'})
            if functions:
                functions.append({'function': 'minecraft:explosion_decay'})
                entry['functions'] = functions
            if silk:
                entry = {'type': 'minecraft:alternatives', 'children': [{
                    'type': 'minecraft:item', 'name': rl(silk),
                    'conditions': [{'condition': 'minecraft:match_tool', 'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}]}, entry]}
            pool = {'rolls': 1, 'entries': [entry]}
            if not functions and not silk:
                pool['conditions'] = [{'condition': 'minecraft:survives_explosion'}]
            pools.append(pool)
        self.data('loot_tables/blocks/' + block, {'type': 'minecraft:block', 'pools': pools, 'random_sequence': rl('blocks/' + block)})

    def material_tag(self, registry, id, *values):
        """Forge and Fabric name material tags differently. Recipes use the tag in our own namespace, it holds our entries and both others."""
        forge, fabric = 'forge:' + FORGE_NAMES.get(id, id), 'c:' + fabric_name(id)
        self.tag(registry, id, *values, '?#' + forge, '?#' + fabric)
        self.tag(registry, forge, *(re.sub('^#', '#forge:', v) for v in values))
        self.tag(registry, fabric, *('#c:' + fabric_name(v[1:]) if v.startswith('#') else v for v in values))

    def tag(self, registry, id, *values, loader='common', ns=NS):
        """Registry is items, blocks, fluids, damage_type or worldgen/biome. Prefix a value with ? to make it optional."""
        if ':' in id:
            ns, id = id.split(':', 1)
        bucket = self.tags.setdefault(loader, {}).setdefault('data/%s/tags/%s/%s' % (ns, registry, id), [])
        for v in values:
            optional = v.startswith('?')
            v = v[1:] if optional else v
            v = '#' + rl(v[1:]) if v.startswith('#') else rl(v)
            entry = {'id': v, 'required': False} if optional else v
            if entry not in bucket:
                bucket.append(entry)

    def machine_recipe(self, id, type, items=(), fluids=(), out=(), fluids_out=(), catalyst=None, duration=200, heat='none', min_speed=0, energy=0, **extra):
        """Atomworks recipe, the same file works on both loaders. Amounts are in mB.

        items: 'id', '#tag' or (id, count). fluids: (id or '#tag', amount).
        out: id, (id, count) or (id, count, chance). fluids_out: (id, amount).
        """
        recipe = {'type': rl(type)}
        if items:
            recipe['ingredients'] = [_ingredient(i) for i in items]
        if catalyst:
            recipe['catalyst'] = _ingredient(catalyst)
        if fluids:
            recipe['fluid_ingredients'] = [_fluid(f) for f in fluids]
        if out:
            recipe['results'] = [_result(o) for o in out]
        if fluids_out:
            recipe['fluid_results'] = [{'id': rl(n), 'amount': a} for n, a in fluids_out]
        recipe['duration'] = duration
        if heat != 'none':
            recipe['heat'] = heat
        if min_speed:
            recipe['min_speed'] = min_speed
        if energy:
            recipe['energy'] = energy
        recipe.update(extra)
        self.data('recipes/%s/%s' % (type.split(':')[-1], id), recipe)

    def create_recipe(self, id, type, items=(), fluids=(), out=(), fluids_out=(), time=None, heat=None, **extra):
        """Create processing recipe such as crushing, mixing or filling. Fluid amounts are converted to droplets on Fabric."""
        def build(fabric):
            scale = DROPLETS if fabric else 1
            recipe = {'type': 'create:' + type, 'ingredients': [], 'results': []}
            for i in items:
                entry = _ingredient(i)
                count = entry.pop('count', 1)
                recipe['ingredients'] += [entry] * count
            for name, amount in fluids:
                if name.startswith('#'):
                    key = 'fluidTag'
                else:
                    key = 'fluid'
                recipe['ingredients'].append({key: rl(name.lstrip('#')), 'amount': amount * scale})
            recipe['results'] = [_stack(o) for o in out] + [{'fluid': rl(n), 'amount': a * scale} for n, a in fluids_out]
            if time:
                recipe['processingTime'] = time
            if heat:
                recipe['heatRequirement'] = heat
            recipe.update(extra)
            return recipe
        path = 'recipes/%s/%s' % (type, id)
        if fluids or fluids_out:
            self.data(path, build(True), loader='fabric')
            self.data(path, build(False), loader='forge')
        else:
            self.data(path, build(False))

    def shaped(self, id, pattern, key, result, count=1, category='misc'):
        self.data('recipes/crafting/' + id, {'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
                                             'key': {k: _ingredient(v) for k, v in key.items()}, 'result': {'item': rl(result), 'count': count}})

    def shapeless(self, id, items, result, count=1, category='misc'):
        self.data('recipes/crafting/' + id, {'type': 'minecraft:crafting_shapeless', 'category': category,
                                             'ingredients': [_ingredient(i) for i in items], 'result': {'item': rl(result), 'count': count}})

    def smelting(self, id, item, result, xp=0.5, blasting=True):
        base = {'category': 'misc', 'ingredient': _ingredient(item), 'result': rl(result), 'experience': xp}
        self.data('recipes/smelting/' + id, {'type': 'minecraft:smelting', **base, 'cookingtime': 200})
        if blasting:
            self.data('recipes/blasting/' + id, {'type': 'minecraft:blasting', **base, 'cookingtime': 100})


def _ingredient(value):
    count = 1
    if isinstance(value, tuple):
        value, count = value
    entry = {'tag': rl(value[1:])} if value.startswith('#') else {'item': rl(value)}
    if count != 1:
        entry['count'] = count
    return entry


def _fluid(value):
    name, amount = value
    return {'fluid_tag' if name.startswith('#') else 'fluid': rl(name.lstrip('#')), 'amount': amount}


def _result(value):
    if not isinstance(value, tuple):
        value = (value,)
    entry = {'id': rl(value[0])}
    if len(value) > 1 and value[1] != 1:
        entry['count'] = value[1]
    if len(value) > 2 and value[2] != 1:
        entry['chance'] = value[2]
    return entry


def _stack(value):
    """Create writes the item of a result under another key than our own recipes."""
    entry = _result(value)
    return {'item': entry.pop('id'), **entry}


def _png(canvas):
    import io
    buffer = io.BytesIO()
    canvas.image().save(buffer, 'PNG', optimize=True)
    return buffer.getvalue()


def write_atomic(path, payload):
    if path.exists() and path.read_bytes() == payload:
        return False
    path.parent.mkdir(parents=True, exist_ok=True)
    handle, temp = tempfile.mkstemp(dir=path.parent)
    with os.fdopen(handle, 'wb') as f:
        f.write(payload)
    os.chmod(temp, 0o644)
    os.replace(temp, path)
    return True
