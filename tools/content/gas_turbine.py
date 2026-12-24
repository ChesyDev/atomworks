"""Gas turbine, one block. Intake at the front, fuel ports left and right, exhaust and shaft at the back."""
import math

from art.core import Canvas
from art.materials import *
from art.materials import Paint
from art.model import OCT, Machine, Ref

TINTS = ('#d6c08c', '#c98f58', '#a8685c', '#7c5580', '#56598f')
FLAME = 'atomworks:block/gas_turbine_flame'
FRAMES = 12


def scorched():
    """Steel with the colours of heat along its length, straw next to the fire and blue at the far end."""
    shades = [register(ramp(c, 7, mid=3, contrast=0.8)) for c in TINTS]

    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for y in range(h):
            tint = shades[min(len(shades) - 1, y * len(TINTS) // max(h, 1))]
            for x in range(w):
                k = 4 if x == 0 else 2 if x == w - 1 else 3
                out.set(x, y, tint[k + (1 if y == 0 else 0)])
        return out
    return Paint('scorched', fn, material=steel)


def vanes(material, count, hub, low=-3, high=-1):
    """Ring of fixed blades seen from the front."""
    def fn(w, h, rnd, edges):
        out = Canvas(w, h)
        for y in range(h):
            for x in range(w):
                dx, dy = x + 0.5 - w / 2, y + 0.5 - h / 2
                r = math.hypot(dx, dy)
                turn = (math.atan2(dy, dx) / math.tau * count + r * 0.12) % 1
                k = low - 1 if r > w / 2 - 0.6 else high if turn < 0.4 else low
                out.set(x, y, material.shade(k - 1 if r < hub else k))
        return out
    return Paint('vanes%s%s%s' % (material.name, count, hub), fn, material=material, ao=False)


def nacelle(b):
    b.ring(15, 1, 0, 1, steel.plate(1), 'z', inner=steel.dark(-1), close=(True, False))
    b.ring(16, 1.5, 1, 3, steel.plate(1), 'z', inner=steel.dark(-2))
    b.ring(15, 1, 3, 4, steel, 'z', inner=steel.dark(-2))
    b.ring(13.4, 1, 4, 6, steel.facet(1), 'z', inner=dark_steel.dark(-2))
    b.disc(12, 4.75, vanes(dark_steel, 11, 3), 'z', side='north')
    b.octagon(11.6, 5, 6, dark_steel, 'z')


def combustor(b):
    b.octagon(13, 6, 7, dark_steel.facet(1) + dot(None, 0, brass.shade(1)), 'z')
    b.octagon(12, 7, 10, dark_steel.facet(1, -1), 'z')
    b.ring(13.4, 0.7, 7.5, 9, copper, 'z', inner=copper.dark())
    b.stub('west', 2, w=6, collar=8, length=1.25)
    b.stub('east', 14, w=6, collar=8, length=1.25)
    for angle in (0, 45):
        for x, y in ((8, 14.25), (8, 1.75)) + (() if not angle else ((1.75, 8), (14.25, 8))):
            b.box((x - 0.75, y - 0.75, 9), (x + 0.75, y + 0.75, 10.5), copper, rot=('z', angle, (8, 8, 9.75)) if angle else None)


def exhaust(b):
    b.octagon(11, 10, 13, scorched(), 'z', close=(True, False))
    b.ring(13, 1.5, 13, 16, dark_steel.facet(1), 'z', inner=dark_steel.dark(-3))
    b.ring(13.4, 1, 14, 15, dark_steel.facet(0, -1), 'z', inner=dark_steel.dark(-3))
    b.disc(11, 13, vanes(graphite, 9, 3, -2, 0), 'z')
    b.octagon(6, 13, 14.5, dark_steel, 'z')


def stand(b):
    b.box((2, 0, 6), (14, 2, 14.5), dark_steel, down=dark_steel.panel(2))
    for x in (2, 12):
        b.box((x, 0, 4.1), (x + 2, 5, 6), dark_steel, up=brass)
        b.box((x, 2, 11.9), (x + 2, 5, 13.9), dark_steel, up=brass)


def rotor(r):
    r.octagon(5, 1.5, 4.25, brass, 'z')
    r.octagon(3.4, 0.75, 1.5, brass, 'z')
    r.octagon(1.8, 0.25, 0.75, brass, 'z')


def blade(r):
    """The renderer draws it twelve times around the axis."""
    r.box((6.2, 9.8, 2.4), (9.8, 14.2, 2.8), titanium.plate(1), rot=('y', 45))


def flat_fan(r):
    for n, angle in enumerate((0, 45)):
        for a, c in (((6.8, 9.8), (9.2, 14.2)), ((6.8, 1.8), (9.2, 6.2)), ((1.8, 6.8), (6.2, 9.2)), ((9.8, 6.8), (14.2, 9.2))):
            r.box((*a, 2.5 + n * 0.3), (*c, 2.8 + n * 0.3), titanium.plate(1), rot=('z', angle, (8, 8, 3)) if angle else None)


def flame_frames():
    """Blue at the nozzle, orange at the tips. Every wave runs a whole number of times per loop."""
    steps = (('#e8f8ff', 215), ('#9fd8ff', 205), ('#5fa8ff', 190), ('#5a74f0', 165), ('#a06ad8', 150), ('#f08a4a', 170), ('#ffae3c', 165), ('#ff8424', 130), ('#e85a1c', 80))
    frames = []
    for t in range(FRAMES):
        c = Canvas(16, 16)
        for x in range(16):
            wave = lambda k, m, p: math.sin(math.tau * (k * x / 16 + m * t / FRAMES + p))
            length = 11.2 + 1.8 * wave(3, 2, 0) + 1.5 * wave(5, -1, 0.3) + 1.2 * wave(7, 3, 0.6)
            for y in range(16):
                f = (y + 0.5 + 0.7 * wave(2, 3, y * 0.13)) / length
                if f < 1:
                    color, alpha = steps[min(len(steps) - 1, int(max(0, f) * len(steps)))]
                    c.set(x, y, color, alpha)
        frames.append(c)
    return frames


def haze():
    """Uneven puff in three steps of opacity. White, the particle gives it a colour."""
    c = Canvas(16, 16)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            turn = math.atan2(dy, dx)
            r = math.hypot(dx, dy) + 0.9 * math.sin(3 * turn + 0.7) + 0.6 * math.sin(5 * turn)
            alpha = 255 if r < 3.4 else 185 if r < 5.2 else 120 if r < 6.8 else 0
            if alpha:
                c.set(x, y, '#ffffff', alpha)
    return c


def spark():
    return Canvas(8, 8).stamp(['..2222..', '.233332.', '23344332', '23444432', '23444432', '23344332', '.233332.', '..2222..'], 0, 0,
                              {'2': '#c8c8c8', '3': '#e6e6e6', '4': '#ffffff'})


def shell(p, w, start, end, u):
    """Eight thin walls around the shaft, visible from both sides."""
    side, r = w * OCT, w / 2
    uv = [u, 0, u + side, end - start]
    for angle in (0, 45):
        rot = ('z', angle, (8, 8, start)) if angle else None
        for y in (8 + r, 8 - r):
            p.box((8 - side / 2, y, start), (8 + side / 2, y, end), None, rot=rot, glow=True, solid=False, ao=False, up=Ref(FLAME, uv, 0), down=Ref(FLAME, uv, 180))
        for x in (8 - r, 8 + r):
            p.box((x, 8 - side / 2, start), (x, 8 + side / 2, end), None, rot=rot, glow=True, solid=False, ao=False, west=Ref(FLAME, uv, 270), east=Ref(FLAME, uv, 90))


def build(g):
    g.animated('block/gas_turbine_flame', flame_frames(), 2, True)
    g.texture('block/power_haze', haze())
    g.texture('block/power_spark', spark())
    m = Machine(g, 'gas_turbine')
    b = m.part('block')
    nacelle(b)
    combustor(b)
    exhaust(b)
    stand(b)
    rotor(m.part('rotor'))
    blade(m.part('blade'))
    m.part('heat').disc(10, 13.05, glow('orange', 'heat', 1), 'z')
    f = m.part('flame', 'translucent')
    shell(f, 9, 14, 22, 0)
    shell(f, 6.4, 14, 25, 5)
    m.item('block', 'rotor', extra=lambda i: (flat_fan(i), i.shaft('z', 14, 16)))
    m.state('horizontal')
    m.save()
    g.drop_self('gas_turbine')
    g.name('block', 'gas_turbine', 'Gas Turbine')
    g.lang('block.atomworks.gas_turbine.tooltip.summary', 'Burns _gas_ such as hydrogen or methane and gives fast and strong _rotation_ at the back.')
    g.lang('block.atomworks.gas_turbine.tooltip.condition1', 'When supplied with fuel gas')
    g.lang('block.atomworks.gas_turbine.tooltip.behaviour1', 'Turns the shaft at the back. Some fuels leave _exhaust gas_ that pipes can take from the side ports, the rest is vented.')
    g.lang('block.atomworks.gas_turbine.tooltip.condition2', 'When powered by redstone')
    g.lang('block.atomworks.gas_turbine.tooltip.behaviour2', '_Stops_ and saves fuel.')
    g.lang('goggles.atomworks.stopped_by_redstone', 'Stopped by redstone')
    g.lang('goggles.atomworks.fuel_for', 'Fuel for %s')
