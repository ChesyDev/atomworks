"""Sequenced assembly lines and the large mechanical crafting recipes."""
from gen.generator import DROPLETS, rl


def ingredient(value):
    return {'tag': rl(value[1:])} if value.startswith('#') else {'item': rl(value)}


def sequenced(g, id, start, item, steps, results, loops=1):
    """The unfinished product looks like item. Steps are 'press', ('cut', ticks), ('fill', fluid, mB), ('add', item) or ('use', item), use keeps the item."""
    def step(value, scale):
        kind, *args = (value,) if isinstance(value, str) else value
        recipe = {'type': 'create:' + {'press': 'pressing', 'cut': 'cutting', 'fill': 'filling'}.get(kind, 'deploying'), 'ingredients': [ingredient(item)],
                  'results': [{'id': rl(item)}]}
        if kind == 'cut':
            recipe['processing_time'] = args[0]
        elif kind == 'fill':
            recipe['ingredients'].append({'type': 'fluid_stack' if scale > 1 else 'neoforge:single', 'fluid': rl(args[0]), 'amount': args[1] * scale})
        elif kind != 'press':
            recipe['ingredients'].append(ingredient(args[0]))
            if kind == 'use':
                recipe['keep_held_item'] = True
        return recipe

    def build(scale):
        return {'type': 'create:sequenced_assembly', 'ingredient': ingredient(start), 'transitional_item': {'id': rl(item)}, 'loops': loops,
                'sequence': [step(value, scale) for value in steps], 'results': results}
    path = 'recipe/sequenced_assembly/' + id
    if any(value[0] == 'fill' for value in steps):
        g.data(path, build(DROPLETS), loader='fabric')
        g.data(path, build(1), loader='neoforge')
    else:
        g.data(path, build(1))


def mechanical(g, id, pattern, key, count=1):
    g.data('recipe/mechanical_crafting/' + id, {
        'type': 'create:mechanical_crafting', 'accept_mirrored': False, 'category': 'misc', 'key': {k: ingredient(v) for k, v in key.items()}, 'pattern': pattern,
        'result': {'count': count, 'id': rl(id)}, 'show_notification': False})


def lines(g):
    sequenced(g, 'processor', 'silicon_wafer', 'silicon_wafer', [
        ('fill', 'polymer_resin', 50), ('use', 'excimer_cell'), ('add', '#c:nuggets/gold'), ('add', '#c:nuggets/tantalum'),
    ], [{'id': 'atomworks:processor', 'chance': 90.0}, {'id': 'atomworks:silicon_dust', 'chance': 6.0}, {'id': 'atomworks:basic_circuit', 'chance': 4.0}], loops=2)
    sequenced(g, 'quantum_processor', 'gallium_arsenide_wafer', 'gallium_arsenide_wafer', [
        ('add', 'processor'), ('add', 'superconducting_wire'), ('add', '#c:nuggets/ytterbium'), ('add', '#c:nuggets/rubidium'), ('fill', 'liquid_helium', 100),
    ], [{'id': 'atomworks:quantum_processor'}], loops=2)
    sequenced(g, 'turbine_blade', '#c:plates/superalloy', 'superalloy_plate', [
        ('add', '#c:nuggets/rhenium'), 'press', ('cut', 100), ('add', '#c:nuggets/hafnium'), ('add', '#c:nuggets/yttrium'), 'press',
    ], [{'id': 'atomworks:turbine_blade'}])
    sequenced(g, 'lithium_cell', '#c:plates/aluminum', 'aluminum_plate', [
        ('add', '#c:dusts/lithium'), ('add', '#c:dusts/cobalt'), ('add', 'polymer_sheet'), ('add', '#c:dusts/graphite'), 'press',
    ], [{'id': 'atomworks:lithium_cell', 'count': 2}])
    for gem in ('ruby', 'garnet'):
        sequenced(g, gem + '_lens', gem + '_boule', gem + '_boule', [('cut', 200), ('add', '#c:dusts/cerium'), 'press'], [{'id': 'atomworks:%s_lens' % gem, 'count': 2}])


def large_machines(g):
    mechanical(g, 'collision_chamber', [' SGS ', 'SIKIS', 'GQCXG', 'SLKLS', ' SGS '], {
        'S': '#c:plates/stainless_steel', 'G': 'lead_glass', 'I': '#c:ingots/iridium', 'K': 'superconducting_coil', 'Q': 'quantum_processor', 'C': 'lead_lined_casing',
        'X': 'spectrometer', 'L': '#c:ingots/lutetium'})
    mechanical(g, 'fusion_controller', [' TTT ', 'TPGPT', 'OQCQO', 'TPRPT', ' TTT '], {
        'T': '#c:plates/titanium', 'P': 'processor', 'G': 'fusion_glass', 'O': '#c:ingots/osmium', 'Q': 'quantum_processor', 'C': 'titanium_casing', 'R': 'server_rack'})
    mechanical(g, 'hydrogen_jetpack', [' FPF ', 'TCLCT', 'TCSCT', ' B B '], {
        'F': 'carbon_fiber', 'P': 'processor', 'T': '#c:plates/titanium', 'C': 'canister', 'L': '#c:ingots/lanthanum', 'S': '#c:ingots/scandium', 'B': 'turbine_blade'})


def build(g):
    lines(g)
    large_machines(g)
