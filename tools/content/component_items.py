"""Textures and flat models for all material and component items."""
from art.parts import COMPONENTS
from gen import ids

RODS = ('graphite_electrode', 'empty_fuel_rod', 'uranium_fuel_rod', 'mox_fuel_rod', 'thorium_fuel_rod', 'hot_spent_fuel_rod', 'spent_fuel_rod')


def build(g):
    for id in ids.COMPONENTS:
        g.texture('item/' + id, COMPONENTS[id]())
        g.flat_item(id, parent='minecraft:item/handheld' if id in RODS else 'minecraft:item/generated')
