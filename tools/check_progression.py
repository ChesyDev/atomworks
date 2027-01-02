#!/usr/bin/env python3
"""Checks the generated recipes, tags and worldgen: can everything be made in survival, is everything used, are ids and limits right.

python3 tools/check_progression.py: check both loaders
python3 tools/check_progression.py processor: print the steps to one item or fluid as well

Vanilla, loader and Create data are read from the Gradle cache, so Gradle has to run once before.
"""
import json
import re
import sys
import zipfile
from collections import defaultdict
from dataclasses import dataclass
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))

from gen import ids
from gen.generator import ALLOYS, ELEMENTS, FLUIDS, ROOT, rl

GRADLE = Path.home() / '.gradle/caches'
JARS = {
    'minecraft': 'fabric-loom/{minecraft_version}/minecraft-merged.jar',
    'neoforge': 'modules-2/files-2.1/net.neoforged/neoforge/{neoforge_version}/*/*-universal.jar',
    'fabric': 'modules-2/files-2.1/net.fabricmc.fabric-api/fabric-convention-tags-v2/*/*/*.jar',
    'create_neoforge': 'modules-2/files-2.1/com.simibubi.create/create-{minecraft_version}/{create_neoforge_version}/*/*.jar',
    'create_fabric': 'modules-2/files-2.1/com.simibubi.create/create-fucked-up-{minecraft_version}/{create_fabric_version}/*/*.jar',
}
FABRIC_WORLDGEN = ROOT / 'fabric/src/main/java/com/chesy/atomworks/worldgen/FabricWorldgen.java'
DROPLETS = 81

# Item inputs, fluid inputs, item outputs, fluid outputs.
LIMITS = {
    'atomworks:liquefaction': (0, 1, 0, 1), 'atomworks:distillation': (0, 1, 1, 6), 'atomworks:electrolysis': (1, 1, 2, 2), 'atomworks:centrifuging': (1, 1, 6, 2),
    'atomworks:reacting': (3, 3, 2, 2), 'atomworks:arc_smelting': (4, 1, 2, 0), 'atomworks:crystal_growing': (3, 1, 1, 0), 'atomworks:laser_etching': (1, 0, 1, 0),
    'atomworks:turbine_fuel': (0, 1, 0, 1), 'atomworks:decay': (1, 0, 1, 0), 'atomworks:fission': (1, 0, 1, 0), 'atomworks:irradiation': (1, 0, 1, 0),
    'atomworks:collision': (2, 1, 1, 0), 'atomworks:fusion': (0, 2, 0, 1), 'atomworks:fuel_cooling': (1, 0, 1, 0), 'atomworks:breeding': (1, 0, 0, 2),
    'atomworks:condensing': (0, 1, 0, 1),
    'create:crushing': (1, 0, 7, 0), 'create:milling': (1, 0, 4, 0), 'create:cutting': (1, 0, 4, 0), 'create:pressing': (1, 0, 2, 0), 'create:splashing': (1, 0, 12, 0),
    'create:haunting': (1, 0, 12, 0), 'create:deploying': (2, 0, 4, 0), 'create:item_application': (2, 0, 4, 0), 'create:sandpaper_polishing': (1, 0, 1, 0),
    'create:filling': (1, 1, 1, 0), 'create:emptying': (1, 0, 1, 1), 'create:mixing': (9, 2, 4, 2), 'create:compacting': (9, 2, 4, 2),
}
TIMED = ('crushing', 'milling', 'cutting', 'mixing', 'compacting')
HEATED = ('mixing', 'compacting')
NEEDS_ENERGY = ('turbine_fuel', 'decay', 'fission', 'collision', 'fusion')
MACHINES = {
    'liquefaction': ['cryocooler'], 'distillation': ['distillation_base', 'distillation_tray'], 'electrolysis': ['electrolyzer'], 'centrifuging': ['centrifuge'],
    'reacting': ['chemical_reactor'], 'arc_smelting': ['arc_furnace'], 'crystal_growing': ['crystal_puller'], 'laser_etching': ['laser_etcher'],
    'turbine_fuel': ['gas_turbine'], 'decay': ['radioisotope_generator'], 'fission': ['fission_core'], 'irradiation': ['fission_core', 'uranium_fuel_rod'],
    'collision': ['ion_injector', 'beam_pipe', 'superconducting_magnet', 'collision_chamber', '~atomworks:liquid_helium'],
    'fusion': ['fusion_controller', 'fusion_vessel', 'fusion_coil', 'fusion_glass'], 'fuel_cooling': ['spent_fuel_rack'],
    'breeding': ['breeding_blanket', 'fission_core', 'uranium_fuel_rod'], 'condensing': ['cooling_tower'],
}
TRANSMUTATION = ('fission', 'irradiation', 'decay', 'collision', 'fusion', 'breeding')
INTAKE = {'~atomworks:' + gas: 1000 for gas in ('air', 'nether_air', 'end_air', 'seawater')}
VENTS = {'atomworks:natural_gas_vent': '~atomworks:natural_gas', 'atomworks:brimstone_vent': '~atomworks:sulfur_dioxide'}
UNOBTAINABLE = re.compile(
    r'.*(_spawn_egg|command_block|structure_block|structure_void|infested_.*|spawner|vault|farmland|dirt_path)|minecraft:(air|barrier|light|jigsaw|bedrock|debug_stick|'
    r'knowledge_book|end_portal_frame|petrified_oak_slab|budding_amethyst|reinforced_deepslate|chorus_plant|frogspawn|bundle|player_head)|create:(creative_.*|incomplete_.*|'
    r'unprocessed_.*|crushed_raw_(?!iron|gold|copper|zinc).*|chromatic_compound|refined_radiance.*|shadow_steel.*|handheld_worldshaper|wand_of_symmetry)')
# Things that grow back or never run out, only used to find real gain loops.
RENEWABLE = ('#minecraft:logs', '#minecraft:planks', '#minecraft:coals', '#minecraft:sand', '#c:gravels', '#c:dyes', '#atomworks:carbonates', '#c:glass_panes/colorless',
             '#c:glass_blocks/colorless', 'minecraft:coal_block', 'minecraft:sugar', 'minecraft:smooth_stone', 'minecraft:cobblestone', 'minecraft:clay_ball', 'minecraft:book')


@dataclass(frozen=True)
class Recipe:
    """Fluids are written as ~id and counted in mB. Each need is a set of options with an amount, tools are needed but not used up."""
    id: str
    type: str
    needs: tuple
    tools: tuple
    out: dict
    own: bool


def find_jar(name):
    properties = dict(line.split('=', 1) for line in (ROOT / 'gradle.properties').read_text().splitlines() if re.match(r'\w+=', line))
    found = [p for p in GRADLE.glob(JARS[name].format(**properties)) if not p.name.endswith('-sources.jar')]
    if not found:
        sys.exit('No jar for %s in %s, run Gradle once so it downloads everything' % (name, GRADLE))
    return max(found)


class Data:
    """Everything one loader sees. Files are stored by kind, such as recipe or tags/item, and id."""

    def __init__(self, loader):
        self.loader = loader
        self.files = defaultdict(dict)
        self.own = defaultdict(dict)
        self.tags = defaultdict(lambda: defaultdict(list))
        self.known = {'item': set(), 'block': set(), 'fluid': {'minecraft:water', 'minecraft:lava'}, 'worldgen/biome': set()}
        self.modifiers = {p.stem: json.loads(p.read_text()) for p in (ROOT / 'neoforge/src/generated/resources/data/atomworks/neoforge/biome_modifier').glob('*.json')}
        self.problems = []
        self.resolved = {}
        for name in ('minecraft', loader, 'create_' + loader):
            self.read_jar(find_jar(name))
        for folder in ('common', loader):
            for part in ('generated', 'main'):
                base = ROOT / folder / 'src' / part / 'resources'
                for path in base.glob('data/**/*.json'):
                    self.add(path.relative_to(base).as_posix(), path.read_bytes(), True)
        self.known['item'] |= {rl(i) for i in [*ids.all_items(), *ids.all_blocks(), *ids.SHIP_MACHINES]}
        self.known['block'] |= {rl(i) for i in [*ids.all_blocks(), *ids.SHIP_MACHINES]}
        self.known['fluid'] |= {rl(i) for i in ids.all_fluids()}

    def read_jar(self, path):
        with zipfile.ZipFile(path) as jar:
            names = set(jar.namelist())
            for name in names:
                if re.fullmatch(r'data/[a-z_]+/(recipe|tags/(item|block|fluid|worldgen/biome)|worldgen/biome)/.+\.json', name):
                    self.add(name, jar.read(name), False)
                elif match := re.fullmatch(r'assets/(minecraft|create)/lang/en_us\.json', name):
                    for key in json.loads(jar.read(name)):
                        if entry := re.fullmatch(r'(item|block)\.%s\.([a-z0-9_]+)' % match[1], key):
                            if 'assets/%s/models/item/%s.json' % (match[1], entry[2]) in names:
                                self.known['item'].add('%s:%s' % (match[1], entry[2]))
                            if 'assets/%s/blockstates/%s.json' % (match[1], entry[2]) in names:
                                self.known['block'].add('%s:%s' % (match[1], entry[2]))

    def add(self, name, payload, own):
        _, namespace, rest = name[:-len('.json')].split('/', 2)
        kind = re.match(r'tags/worldgen/[a-z_]+|tags/[a-z_]+|worldgen/[a-z_]+|loot_table/blocks|neoforge/[a-z_]+|[a-z_]+', rest)[0]
        id, content = '%s:%s' % (namespace, rest[len(kind) + 1:]), json.loads(payload)
        if kind.startswith('tags/'):
            self.tags[kind[5:]][id] += content['values']
        elif kind == 'worldgen/biome':
            self.known[kind].add(id)
        else:
            self.files[kind][id] = content
        if own:
            self.own[kind][id] = content

    def problem(self, text):
        if text not in self.problems:
            self.problems.append(text)

    def members(self, registry, tag):
        """Everything in a tag. Unknown entries of our own tags are reported."""
        key = registry, tag
        if key not in self.resolved:
            self.resolved[key] = frozenset()
            found = set()
            for value in self.tags[registry].get(tag, []):
                required = isinstance(value, str) or value.get('required', True)
                value = value if isinstance(value, str) else value['id']
                if value.startswith('#'):
                    if value[1:] in self.tags[registry]:
                        found |= self.members(registry, value[1:])
                    elif required and tag in self.own['tags/' + registry]:
                        self.problem('tag %s %s needs missing tag %s' % (registry, tag, value))
                elif value in self.known[registry]:
                    found.add(value)
                elif (required or value.startswith('atomworks:')) and tag in self.own['tags/' + registry]:
                    self.problem('tag %s %s has unknown entry %s' % (registry, tag, value))
            self.resolved[key] = frozenset(found)
        return self.resolved[key]

    def options(self, entry):
        """Item ids that fit an ingredient."""
        if isinstance(entry, list):
            return frozenset().union(*map(self.options, entry))
        return self.members('item', entry['tag']) if 'tag' in entry else frozenset([entry['item']]) if 'item' in entry else frozenset()

    def fluid_need(self, entry, scale=1):
        tag = entry.get('fluid_tag') or entry.get('tag')
        fluids = self.members('fluid', tag) if tag else [entry['fluid']] if 'fluid' in entry else []
        return frozenset('~' + f for f in fluids), entry['amount'] / scale

    def parse(self, id, r, own):
        namespace, kind = r['type'].split(':')
        scale = DROPLETS if namespace == 'create' and self.loader == 'fabric' else 1
        needs, tools, out = [], [], defaultdict(float)

        def need(entry, count=1):
            needs.append(self.fluid_need(entry, scale) if 'amount' in entry else (self.options(entry), count))

        def give(result):
            if 'amount' in result:
                out['~' + result['id']] += result['amount'] / scale
            else:
                out[result['id']] += result.get('count', 1) * result.get('chance', 1)

        if kind in ('crafting_shaped', 'mechanical_crafting'):
            text = ''.join(r['pattern'])
            for key, entry in r['key'].items():
                need(entry, text.count(key))
            give(r['result'])
        elif kind in ('crafting_shapeless', 'smelting', 'blasting', 'smoking', 'campfire_cooking', 'stonecutting'):
            for entry in r.get('ingredients', [r.get('ingredient')]):
                need(entry)
            give(r['result'])
        elif kind == 'smithing_transform':
            for part in ('base', 'addition', 'template'):
                need(r[part])
            give(r['result'])
        elif kind == 'sequenced_assembly':
            need(r['ingredient'])
            for step in r['sequence']:
                for entry in step['ingredients'][1:]:
                    if step.get('keep_held_item'):
                        tools.append(self.options(entry))
                    elif 'amount' in entry:
                        options, amount = self.fluid_need(entry, scale)
                        needs.append((options, amount * r.get('loops', 1)))
                    else:
                        need(entry, r.get('loops', 1))
            total = sum(result.get('chance', 1) for result in r['results'])
            for result in r['results']:
                give({**result, 'chance': result.get('chance', 1) / total})
        elif namespace in ('create', 'atomworks'):
            for i, entry in enumerate(r.get('ingredients', [])):
                if i == 1 and r.get('keep_held_item'):
                    tools.append(self.options(entry))
                else:
                    need(entry, entry.get('count', 1) if isinstance(entry, dict) else 1)
            needs += [self.fluid_need(entry) for entry in r.get('fluid_ingredients', [])]
            if 'container' in r:
                need(r['container'])
            if 'catalyst' in r:
                tools.append(self.options(r['catalyst']))
            for result in r.get('results', []) + r.get('fluid_results', []):
                give(result)
        else:
            return None
        if namespace == 'atomworks':
            tools += [frozenset([m if m.startswith('~') else rl(m)]) for m in MACHINES[kind]]
        return Recipe(id, r['type'], tuple(needs), tuple(tools), dict(out), own)

    def recipes(self):
        conditions = ('neoforge:conditions', 'fabric:load_conditions', 'porting_lib:conditions')
        for id, r in self.files['recipe'].items():
            if id in self.own['recipe'] or not any(c in r for c in conditions):
                recipe = self.parse(id, r, id in self.own['recipe'])
                if recipe:
                    yield recipe


def walk(node):
    """All dictionaries inside a JSON tree."""
    if isinstance(node, dict):
        yield node
    for child in node.values() if isinstance(node, dict) else node if isinstance(node, list) else ():
        yield from walk(child)


def check_ids(data):
    """Every id in our recipes, tags and loot tables has to exist, and every tag used by a recipe needs content."""
    for id, recipe in data.own['recipe'].items():
        for node in walk(recipe):
            for key, registry in (('item', 'item'), ('fluid', 'fluid'), ('id', 'fluid' if 'amount' in node else 'item')):
                if isinstance(node.get(key), str) and node[key] not in data.known[registry]:
                    data.problem('recipe %s uses unknown %s %s' % (id, registry, node[key]))
            for key, registry in (('tag', 'item'), ('fluid_tag', 'fluid')):
                if key in node and 'type' not in node and not data.members(registry, node[key]):
                    data.problem('recipe %s uses empty tag %s' % (id, node[key]))
    for registry in ('item', 'block', 'fluid', 'worldgen/biome'):
        for tag in data.own['tags/' + registry]:
            data.members(registry, tag)
    for block, table in data.own['loot_table/blocks'].items():
        for node in walk(table):
            if node.get('type') == 'minecraft:item' and node['name'] not in data.known['item']:
                data.problem('loot table %s drops unknown item %s' % (block, node['name']))


def check_limits(data):
    for id, r in data.own['recipe'].items():
        steps = r['sequence'] if r['type'].endswith('sequenced_assembly') else [r]
        for step in steps:
            if step['type'] not in LIMITS:
                continue
            entries, results = step.get('ingredients', []), step.get('results', [])
            fluids = [e for e in entries if 'amount' in e]
            counts = (len(entries) - len(fluids), len(fluids) + len(step.get('fluid_ingredients', [])),
                      sum('amount' not in e for e in results), sum('amount' in e for e in results) + len(step.get('fluid_results', [])))
            if any(have > limit for have, limit in zip(counts, LIMITS[step['type']])):
                data.problem('recipe %s is over the limit of %s: %s > %s' % (id, step['type'], counts, LIMITS[step['type']]))
            namespace, kind = step['type'].split(':')
            if namespace == 'create' and ('processing_time' in step and kind not in TIMED or 'heat_requirement' in step and kind not in HEATED):
                data.problem('recipe %s has a time or heat that %s does not allow' % (id, step['type']))
            if namespace == 'atomworks' and kind in NEEDS_ENERGY and not step.get('energy'):
                data.problem('recipe %s has no energy' % id)
            if any(not 0 < e.get('count', 1) <= 64 or not 0 < e.get('chance', 1) <= 1 for e in [*entries, *results]) and step is r:
                data.problem('recipe %s has a bad count or chance' % id)


def check_conflicts(data, recipes):
    """Two recipes of one type for the same input would be picked at random."""
    seen = defaultdict(list)
    for r in recipes:
        if not r.type.startswith('minecraft:') and r.type != 'create:mechanical_crafting' and r.needs:
            seen[r.type, len(r.needs), len(r.tools)].append(r)
    for group in seen.values():
        for i, a in enumerate(group):
            for b in group[i + 1:]:
                if (a.own or b.own) and all(any(x & y for y, _ in b.needs) for x, _ in a.needs) and all(any(x & y for x, _ in a.needs) for y, _ in b.needs) \
                        and all(any(x & y for y in b.tools) for x in a.tools):
                    data.problem('recipes %s and %s have the same input' % (a.id, b.id))


def check_packing(data):
    """A press over a basin packs nine or four equal items first, so compacting recipes must not use items with such a recipe."""
    packed = set()
    for r in data.files['recipe'].values():
        if r['type'] == 'minecraft:crafting_shaped' and len(r['key']) == 1 and ''.join(r['pattern']) in [next(iter(r['key'])) * n for n in (4, 9)]:
            packed |= data.options(next(iter(r['key'].values())))
    for id, r in data.own['recipe'].items():
        if r['type'] == 'create:compacting':
            for item in sorted(packed & set().union(*(data.options(e) for e in r['ingredients'] if 'amount' not in e))):
                data.problem('compacting recipe %s uses %s, the press would pack it instead' % (id, item))


def world_drops(data):
    """Blocks that generate in the world and what they drop. Both loaders have to add the same features to the same biomes."""
    added = {(m['biomes'], m['step'], *m['features']) for m in data.modifiers.values()}
    in_java = {('#atomworks:' + tag, step.lower(), *map(rl, re.findall(r'"([a-z_]+)"', names)))
               for tag, step, names in re.findall(r'add\("([^"]+)", Decoration\.(\w+),([^;]+)\);', FABRIC_WORLDGEN.read_text())}
    for biomes, step, *_ in added ^ in_java:
        data.problem('FabricWorldgen.java and the NeoForge biome modifiers differ for %s in %s' % (biomes, step))
    placed = {feature for _, _, *features in added for feature in features}
    for id in sorted(placed ^ set(data.own['worldgen/placed_feature'])):
        data.problem('placed feature %s is missing or not added to any biome' % id)
    blocks = set()
    for id in placed & set(data.own['worldgen/placed_feature']):
        configured = data.own['worldgen/configured_feature'].get(data.own['worldgen/placed_feature'][id]['feature'])
        blocks |= {node['Name'] for node in walk(configured) if node.get('Name', '').startswith('atomworks:')}
    drops, unfinished, ores = set(), [], {rl(block): mineral for block, (mineral, _, _) in ids.ores().items()}
    for block in sorted(blocks):
        if block not in data.known['block']:
            data.problem('worldgen places unknown block ' + block)
        elif block in data.own['loot_table/blocks']:
            drops |= {node['name'] for node in walk(data.own['loot_table/blocks'][block]) if node.get('type') == 'minecraft:item'}
        elif block not in VENTS:
            unfinished.append(block)
            drops |= {block, *data.members('item', 'atomworks:minerals/' + ores.get(block, 'manganese_nodule'))}
    if unfinished:
        data.problem('no loot table for %s, the usual drops are used for this check' % ', '.join(unfinished))
    return blocks, drops


def reach(recipes, start, blocks):
    """Maps everything that can be made to the recipe that makes it first."""
    intake = frozenset(['atomworks:atmospheric_intake'])
    sources = [Recipe('atmospheric intake', 'world', (), (intake,), INTAKE, False)]
    sources += [Recipe(vent, 'world', (), (intake,), {gas: 1000}, False) for vent, gas in VENTS.items() if vent in blocks]
    reactor = tuple(frozenset(['atomworks:' + id]) for id in ('fission_core', 'uranium_fuel_rod', 'reactor_controller', 'reactor_port'))
    sources += [Recipe('reactor vessel', 'world', ((frozenset(['~minecraft:water']), 1),), reactor, {'~atomworks:steam': 5}, False),
                Recipe('steam turbine', 'world', ((frozenset(['~atomworks:steam']), 1),), (frozenset(['atomworks:steam_turbine']),), {'~atomworks:exhaust_steam': 1}, False),
                Recipe('decay of tritium', 'world', ((frozenset(['~atomworks:tritium']), 1),), (), {'~atomworks:helium_3': 1}, False)]
    found = dict.fromkeys(sorted(start))
    pending = [*sources, *recipes]
    while True:
        new, waiting = {}, []
        for r in pending:
            if all(any(o in found for o in options) for options in [*(options for options, _ in r.needs), *r.tools]):
                for key in r.out:
                    if key not in found:
                        new.setdefault(key, r)
            else:
                waiting.append(r)
        if not new:
            return found
        found.update(new)
        pending = waiting


def check_uses(data, recipes):
    """Each element needs a recipe that turns it into something else. Fluids, alloys and components must not be dead ends."""
    samples = {}
    for e in ELEMENTS:
        samples[e['id']] = {'~' + rl(f['id']) for f in FLUIDS if f['element'] == e['id']} | data.members('item', 'atomworks:elements/' + e['id'])
    materials = {rl(id) for id in ids.COMPONENTS if id not in ('fertilizer', 'iodine_tablets', 'vitrified_waste')} | {'~' + rl(f['id']) for f in FLUIDS}
    materials |= {rl(a['id'] + '_ingot') for a in ALLOYS} | {rl(id) for id in ids.mineral_items()}
    used, unused = {'~atomworks:steam'}, dict(samples)
    for r in recipes:
        if r.own:
            inputs = [options for options, _ in r.needs] + list(r.tools)
            used |= set().union(*inputs)
            for id, sample in list(unused.items()):
                if any(options & sample for options in inputs) and not all(key in sample for key in r.out):
                    del unused[id]
    for id in unused:
        data.problem('element %s has no use' % id)
    for key in sorted(materials - used):
        data.problem('%s is not used by any recipe' % key.lstrip('~'))


def check_gain(data, recipes):
    """Looks for a set of recipes that together gives more than it takes, with a small linear program.

    Things that chemistry can make from air, water, sea, lava, sand and plants alone never run out and are left out. No other thing may grow in number.
    """
    free = {'~minecraft:water', '~minecraft:lava', *INTAKE, *VENTS.values()}
    for value in RENEWABLE:
        free |= data.members('item', value[1:]) if value.startswith('#') else {value}
    chemical = [r for r in recipes if r.needs and r.type.split(':')[1] not in TRANSMUTATION]
    size = 0
    while size < len(free):
        size = len(free)
        for r in chemical:
            if all(options & free for options, _ in r.needs):
                free |= set(r.out)
    own = [r for r in recipes if r.own]
    touched = set().union(*(options for r in own for options, _ in r.needs), *(r.out for r in own)) | free
    used = [r for r in recipes if r.own or all(options & touched for options, _ in r.needs) and any(key in touched for key in r.out)]
    used = [r for r in used if not all(options & free for options, _ in r.needs)]
    rows, columns = {}, []

    def row(key):
        return rows.setdefault(key, len(rows))

    groups = {options for r in used for options, _ in r.needs if len(options) > 1 and not options & free}
    for options in groups:
        for option in options:
            columns.append((None, {row(option): -1.0, row(options): 1.0}))
    for r in used:
        column = defaultdict(float)
        for options, amount in r.needs:
            if options and not options & free:
                key = options if len(options) > 1 else next(iter(options))
                column[row(key)] -= amount / (250 if isinstance(key, str) and key.startswith('~') else 1)
        for key, amount in r.out.items():
            if key not in free:
                column[row(key)] += amount / (250 if key.startswith('~') else 1)
        if any(v > 0 for v in column.values()):
            columns.append((r, column))
    matrix = np.zeros((len(rows), len(columns)))
    for j, (_, column) in enumerate(columns):
        for i, v in column.items():
            matrix[i, j] = v
    matrix /= np.abs(matrix).max(axis=0)
    loop = list(np.nonzero(maximize(matrix))[0])
    for j in list(loop):
        rest = [k for k in loop if k != j]
        part = matrix[:, rest]
        if rest and maximize(part[np.abs(part).sum(axis=1) > 0]).any():
            loop = rest
    if loop:
        data.problem('gain loop: ' + ', '.join(sorted(columns[j][0].id for j in loop if columns[j][0])))


def maximize(matrix):
    """Simplex: maximise the sum of matrix @ x with matrix @ x >= 0, x >= 0 and sum(x) <= 1. Only a gain loop can use up the whole sum."""
    m, n = matrix.shape
    rng = np.random.default_rng(1)
    table = np.zeros((m + 2, n + 1))
    table[:m, :n] = -matrix
    table[:m, n] = rng.uniform(1e-7, 2e-7, m)
    table[m, :] = 1
    table[m + 1, :n] = -matrix.sum(axis=0)
    basis = [-1] * (m + 1)
    nonbasic = list(range(n))
    for _ in range(20000):
        j = int(np.argmin(table[-1, :n]))
        if table[-1, j] > -1e-7:
            break
        column = table[:-1, j]
        ratios = np.full(m + 1, np.inf)
        positive = column > 1e-9
        ratios[positive] = table[:-1, n][positive] / column[positive]
        i = int(np.argmin(ratios))
        pivot = table[i, j]
        row, col = table[i] / pivot, table[:, j].copy()
        table -= np.outer(col, row)
        table[i] = row
        table[:, j] = -col / pivot
        table[i, j] = 1 / pivot
        basis[i], nonbasic[j] = nonbasic[j], basis[i]
    share = np.zeros(n)
    for i, j in enumerate(basis):
        if j >= 0:
            share[j] = table[i, n]
    return np.where(share > 1e-6, share, 0) if share.sum() > 0.5 else np.zeros(n)


def print_steps(found, target):
    key = next((k for k in (rl(target), '~' + rl(target)) if k in found), None)
    if key is None:
        print(target + ' can not be made')
        return
    order = {k: i for i, k in enumerate(found)}
    steps, queue = {}, [key]
    while queue:
        key = queue.pop()
        recipe = found[key]
        if recipe is None or key in steps:
            continue
        wanted = [min((o for o in options if o in found), key=order.get) for options in [*(options for options, _ in recipe.needs), *recipe.tools]]
        steps[key] = '%-34s %-22s %s' % (key.split(':')[1], recipe.type.split(':')[-1], ', '.join(w.split(':')[1] for w in wanted))
        queue += wanted
    for key in sorted(steps, key=order.get):
        print('  ' + steps[key])


def check(loader, target=None):
    data = Data(loader)
    recipes = list(data.recipes())
    check_ids(data)
    check_limits(data)
    check_conflicts(data, recipes)
    check_packing(data)
    blocks, drops = world_drops(data)
    start = {i for i in data.known['item'] if not i.startswith('atomworks:') and not UNOBTAINABLE.fullmatch(i)} | {'~minecraft:water', '~minecraft:lava'} | drops
    found = reach(recipes, start, blocks)
    wanted = [rl(i) for i in [*ids.all_items(), *ids.all_blocks(), *ids.SHIP_MACHINES]] + ['~' + rl(i) for i in ids.all_fluids()]
    missing = [key.lstrip('~') for key in wanted if key not in found and key not in blocks]
    if missing:
        data.problem('%d things can not be made: %s' % (len(missing), ', '.join(missing)))
    check_uses(data, recipes)
    check_gain(data, recipes)
    own = sum(r.own for r in recipes)
    print('%s: %d recipes, %d of %d items, blocks and fluids reachable, %d elements, %d problems' % (
        loader, own, sum(k in found or k in blocks for k in wanted), len(wanted), len(ELEMENTS), len(data.problems)))
    if target:
        print_steps(found, target)
    return data.problems


def main():
    problems = {}
    for loader in ('neoforge',):
        for problem in check(loader, sys.argv[1] if len(sys.argv) > 1 and loader == 'neoforge' else None):
            problems.setdefault(problem, []).append(loader)
    for problem, loaders in problems.items():
        print('PROBLEM %s%s' % (problem, '' if len(loaders) == 2 else ' (%s only)' % loaders[0]))
    print('%d problems' % len(problems) if problems else 'OK')
    sys.exit(bool(problems))


if __name__ == '__main__':
    main()
