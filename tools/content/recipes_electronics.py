"""Crystals, wafers, lasers, phosphors, magnets, superconductors and solar cells."""


def crystals(g):
    def grow(id, items, gas, amount=250, out=None, duration=1600):
        g.machine_recipe(id, 'crystal_growing', items=items, fluids=[(gas, amount)], out=[out or id], duration=duration)
    grow('silicon_boule', [('silicon', 8), '#c:dusts/boron'], 'argon')
    grow('gallium_arsenide_boule', [('#c:ingots/gallium', 3), ('arsenic', 3), '#c:dusts/boron'], 'nitrogen')
    grow('ruby_boule', [('alumina', 6), '#c:dusts/chromium'], 'oxygen', duration=1000)
    grow('garnet_boule', [('alumina', 5), ('#c:dusts/yttrium', 3), '#c:dusts/neodymium'], 'argon')
    grow('diamond', [('graphite', 32), '#c:dusts/nickel'], 'hydrogen', 1000, 'minecraft:diamond', 2400)
    g.create_recipe('silicon_wafer', 'cutting', ['silicon_boule'], out=[('silicon_wafer', 8), ('silicon_dust', 1, 0.5)], time=400)
    g.create_recipe('gallium_arsenide_wafer', 'cutting', ['gallium_arsenide_boule'], out=[('gallium_arsenide_wafer', 6)], time=400)


def lasers(g):
    def excimer(id, *gases):
        g.machine_recipe(id, 'reacting', items=['empty_excimer_cell'], fluids=gases, out=['excimer_cell'], duration=200)
    excimer('excimer_cell', ('argon', 100), ('fluorine', 50), ('neon', 100))
    excimer('excimer_cell_with_krypton', ('krypton', 50), ('fluorine', 50), ('neon', 100))
    excimer('excimer_cell_with_xenon', ('xenon', 50), ('hydrochloric_acid', 50), ('neon', 100))

    def etch(id, item, lens, out, duration=200):
        g.machine_recipe(id, 'laser_etching', items=[item], out=[out], catalyst=lens, duration=duration)
    etch('basic_circuit', 'silicon_wafer', 'ruby_lens', ('basic_circuit', 2))
    etch('solar_cell', 'silicon_wafer', 'garnet_lens', 'solar_cell')
    etch('solar_cell_from_gallium_arsenide', 'gallium_arsenide_wafer', 'garnet_lens', ('solar_cell', 3))
    etch('empty_ion_trap', 'silicon_wafer', 'excimer_cell', 'empty_ion_trap', 400)


def phosphors(g):
    def glow(id, items, out):
        g.machine_recipe(id, 'reacting', items=items, fluids=[('oxygen', 250)], out=[(out, 8)], heat='heated', duration=300)
    glow('red_phosphor', [('#c:dusts/yttrium', 2), '#c:dusts/europium'], 'red_phosphor')
    glow('green_phosphor', ['#c:dusts/lanthanum', '#c:dusts/phosphorus', '#c:dusts/terbium'], 'green_phosphor')
    glow('green_phosphor_from_strontium', [('#c:dusts/strontium', 2), ('alumina', 2), '#c:dusts/dysprosium'], 'green_phosphor')
    glow('blue_phosphor', ['#c:dusts/barium', '#c:dusts/magnesium', '#c:dusts/europium'], 'blue_phosphor')
    glow('blue_phosphor_from_thulium', [('#c:dusts/yttrium', 2), 'alumina', '#c:dusts/thulium'], 'blue_phosphor')


def magnets(g):
    g.create_recipe('neodymium_magnet', 'compacting', [('#c:ingots/neodymium_alloy', 2), '#c:plates/nickel'], out=[('neodymium_magnet', 2)])
    g.machine_recipe('samarium_magnet', 'arc_smelting', items=['#c:ingots/samarium', ('#c:ingots/cobalt', 5)], fluids=[('argon', 100)],
                     out=[('samarium_magnet', 3)], duration=400)
    g.create_recipe('superconducting_wire', 'deploying', ['#c:ingots/niobium_titanium', '#c:plates/copper'], out=[('superconducting_wire', 2)])
    g.machine_recipe('superconducting_wire', 'reacting', items=['#c:dusts/yttrium', ('#c:dusts/barium', 2), ('#c:dusts/copper', 3)], fluids=[('oxygen', 500)],
                     out=[('superconducting_wire', 4)], heat='superheated', duration=400)


def thin_film(g):
    g.create_recipe('solar_cell_from_cadmium', 'compacting', ['#c:glass_panes/colorless', '#c:dusts/cadmium', '#c:dusts/tellurium'], out=[('solar_cell', 2)],
                    heat='heated')
    g.create_recipe('solar_cell_from_indium', 'compacting', ['#c:glass_panes/colorless', '#c:dusts/copper', '#c:dusts/indium', '#c:dusts/gallium',
                                                             ('#c:dusts/selenium', 2)], out=[('solar_cell', 4)], heat='heated')


def build(g):
    crystals(g)
    lasers(g)
    phosphors(g)
    magnets(g)
    thin_film(g)
