"""Textures and flat models for all material and component items."""
from art import components
from gen import ids

RODS = ('graphite_electrode', 'silicon_boule', 'ruby_boule', 'empty_fuel_rod', 'uranium_fuel_rod', 'mox_fuel_rod',
        'thorium_fuel_rod', 'spent_fuel_rod')


def build(g):
    for id in ids.COMPONENTS:
        if id == 'empty_ion_trap':
            from art.masters import ion_trap
            canvas = ion_trap()
        else:
            canvas = getattr(components, id)()
        g.texture('item/' + id, canvas)
        g.flat_item(id, parent='minecraft:item/handheld' if id in RODS else 'minecraft:item/generated')
