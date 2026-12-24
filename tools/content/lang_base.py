"""English names of all items, blocks and fluids, plus the creative tabs."""
from gen import ids

TABS = {'machines': 'Atomworks Machines', 'elements': 'Atomworks Elements', 'materials': 'Atomworks Materials', 'fluids': 'Atomworks Fluids'}


def build(g):
    for kind, names in (('item', ids.all_items()), ('block', ids.all_blocks()), ('fluid', ids.all_fluids())):
        for id, name in names.items():
            g.name(kind, id, name)
    for id, name in TABS.items():
        g.lang('itemGroup.atomworks.' + id, name)
