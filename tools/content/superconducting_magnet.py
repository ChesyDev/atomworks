"""Superconducting magnet, a straight ring segment. The beam runs along z, helium pipes connect at the top and the bottom, frost shows when it is cold."""
from art.materials import *
from art.model import Machine
from content.beam_pipe import flange, glass_tube, turned

BLUE = Material('magnet_blue', ['#141d3f', '#1a3068', '#214993', '#2c65b8', '#4283d4', '#6da6e8', '#a6caf4', '#dfeefc'], 3, 'v', 0.42, 0.7, 0.8)
ICE = register(['#7db4d8', '#aed8ee', '#d8f0fa', '#ffffff'])
FLAKE = ['w.w.w', '.wbw.', 'wbwbw', '.wbw.', 'w.w.w']


def creep(reach=3, along='v', seed=0):
    """Ice that grows from both ends of a face toward the middle, with ragged tips."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        across, length = (w, h) if along == 'v' else (h, w)
        for end in (0, 1):
            tall = rnd.randrange(1, reach + 1)
            for i in range(across):
                tall = max(1, min(reach, tall + rnd.choice((-1, -1, 0, 1, 1, 2))))
                for j in range(tall):
                    x, y = i, (length - 1 - j if end else j)
                    k = 3 if j == 0 else (1 if j == tall - 1 and tall > 1 else 2)
                    out.set(*((x, y) if along == 'v' else (y, x)), ICE[k])
        return out
    return Paint('creep%s%s%s' % (reach, along, seed), fn, ao=False)


def ice():
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for y in range(h):
            for x in range(w):
                out.set(x, y, ICE[max(0, 3 - y - (x > w / 2))])
        return out
    return Paint('ice', fn, ao=False)


def body(b):
    for far in (False, True):
        flange(b, 'z', far)
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        b.octagon(8, *at(1.5, 2), dark_steel.facet(0), 'z')
        b.octagon(12.4, *at(2, 2.5), ceramic.facet(0), 'z', ends=ceramic.lid(tone=-1))
        b.octagon(14.6, *at(2.5, 4), ceramic.facet(0), 'z', ends=ceramic.lid(1, 0) + rivet(None, 1))
    drum = b.octagon(14, 4, 12, BLUE.facet(0), 'z')
    for side in ('west', 'east'):
        b.decal(drum[1], side, None, None, 4, 7, dark_steel, depth=0.5)
        b.decal(drum[1], side, None, None, 2, 6, glass_tube(), lift=0.55)
    emblem = lambda c, rnd, px, py: c.stamp(FLAKE, (c.w - 5) // 2, (c.h - 5) // 2, {'w': ICE[3], 'b': ICE[1]})
    drum[2].paints['up'] = drum[2].paints['up'] + Deco(emblem)
    drum[3].paints['east'] = drum[3].paints['east'] + Deco(emblem)
    for z in (4, 10):
        for outer, inner in ((1.5, 4), (14.5, 12)):
            b.box((min(outer, inner), 0, z), (max(outer, inner), 1, z + 2), dark_steel)
            step = outer + (1 if outer < inner else -1)
            b.box((min(step, inner), 1, z), (max(step, inner), 4, z + 2), dark_steel)
    b.stub('up', 14, w=6, collar=8, length=0.9)
    b.stub('down', 2, w=6, collar=8, length=0.9)


def cold(b):
    """Ice on the outside, a second model that is only there while the magnet is cold."""
    b.octagon(14.08, 4.02, 11.98, creep(2), 'z')
    for far in (False, True):
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        for x, y, tall in ((3.6, 3.2, 1.6), (6.2, 0.8, 0.8), (9.4, 0.8, 0.6), (12.6, 3.0, 1.4)):
            b.box((x - 0.5, y - tall, at(2.8, 3.7)[0]), (x + 0.5, y, at(2.8, 3.7)[1]), ice())


def build(g):
    m = Machine(g, 'superconducting_magnet', particle=BLUE.plate(bevel=0))
    body(m.part('block'))
    cold(m.part('frost', moving=False))
    m.item('block')
    m.save()
    g.multipart('superconducting_magnet', [
        {'when': dict(axis=axis, **when), 'apply': turned(m.model_id(part), turn)}
        for part, when in (('block', {}), ('frost', {'cold': 'true'})) for axis, turn in (('z', 0), ('x', 90))])
    g.drop_self('superconducting_magnet')
    g.name('block', 'superconducting_magnet', 'Superconducting Magnet')
    tip = lambda key, value: g.lang('block.atomworks.superconducting_magnet.tooltip.' + key, value)
    tip('summary', 'Straight part of an accelerator ring. Every _cold_ magnet makes the beam _a lot stronger_.')
    tip('condition1', 'When filled with Liquid Helium')
    tip('behaviour1', 'Gets _cold_ and works. It needs a little helium while the beam runs. Magnets that touch _share_ their helium.')
    g.lang('goggles.atomworks.magnet_cold', 'Cold, adds up to %s')
    g.lang('goggles.atomworks.magnet_warm', 'Too warm, needs liquid helium')
