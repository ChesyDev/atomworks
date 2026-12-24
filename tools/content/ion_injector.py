"""Ion injector, the start of the ring. The beam runs along x, the shaft goes in at the back, gas at the front. Four high voltage insulators stand in the corners."""
import numpy as np

from art.materials import *
from art.model import Machine
from content.beam_pipe import flange
from content.collision_chamber import lattice

GOGGLES = {
    'ring_length': 'Ring: %s blocks',
    'ring_magnets': 'Cold magnets: %s of %s',
    'ring_open': 'Ring is open at %s',
    'ring_unloaded': 'The ring is not loaded at %s',
    'ring_too_long': 'Ring is longer than %s blocks',
    'ring_too_short': 'Ring is too short, it needs %s blocks',
    'ring_no_injector': 'Needs an ion injector',
    'ring_no_chamber': 'Needs a collision chamber',
    'ring_two_injectors': 'Only one ion injector per ring, remove the one at %s',
    'ring_two_chambers': 'Only one collision chamber per ring, remove the one at %s',
    'beam_energy': 'Beam: %s of %s MeV',
    'beam_fading': 'Beam: %s MeV',
    'beam_strongest': 'Strongest beam of this ring: %s MeV',
    'beam_none': 'Beam is running',
    'beam_no_rotation': 'Needs rotation',
    'beam_no_target': 'Put a target into the collision chamber',
    'beam_no_projectile': 'Put a projectile into the ion injector',
    'beam_wrong_pair': 'Target and projectile do not fit together',
    'beam_not_enough': 'Needs more target or projectile',
    'beam_no_trap': 'Put an empty ion trap into the collision chamber',
    'beam_full': 'Take the result out of the collision chamber',
    'beam_too_weak': 'Beam is too weak. Add cold magnets, pipes or speed',
    'beam_fits': 'Fits: %s',
}
POSTS = ((2.25, 2.25), (13.75, 2.25), (2.25, 13.75), (13.75, 13.75))
SOURCE = (5, 11)
WALL = 4.5


def insulator(b, x, z, y0, y1, w=3.6, core=2.2):
    """Ribbed ceramic post with a brass ball on top."""
    b.octagon(core, y0, y1, ceramic.facet(0, -1), 'y', (x, z))
    y = y0 + 0.5
    while y + 1 <= y1:
        b.octagon(w, y, y + 1, ceramic.facet(0), 'y', (x, z), ends=ceramic.lid(1, 0))
        y += 2
    b.octagon(2.6, y1, y1 + 0.5, dark_steel.facet(0), 'y', (x, z))
    b.octagon(2.4, y1 + 0.5, y1 + 3, brass.facet(0), 'y', (x, z), ends=brass.lid(1, 0))
    b.octagon(3.2, y1 + 1, y1 + 2.5, brass.facet(0), 'y', (x, z), ends=brass.lid(1, 0))


def base(b):
    slab = b.box((0, 0, 0), (16, 2, 16), dark_steel, down=dark_steel.panel(2))
    for side in ('north', 'south'):
        b.decal(slab, side, None, None, 10, 2, dark_steel.plate(bevel=0) + hazard(0, 0, None, None, 2))
    b.box((4, 2, 4.5), (12, 3.4, 11.5), dark_steel, up=dark_steel.plate(-1))


def column(b):
    """Accelerating tube: ceramic rings around the beam on both sides of the source."""
    for far in (False, True):
        at = lambda p, q: (16 - q, 16 - p) if far else (p, q)
        flange(b, 'x', far)
        b.octagon(6, *at(1.5, 4.2), ceramic.facet(0, -1), 'x')
        for start in (1.9, 3.1):
            b.octagon(8.2, *at(start, start + 0.8), ceramic.facet(0), 'x', ends=ceramic.lid(1, 0))
        b.octagon(11, *at(4.2, 5), brass.facet(0), 'x', ends=brass.lid(1, 0))


def upper(part, paint, reach, thick, x0, x1, size):
    """The three upper sides of the source, they are windows."""
    for turn in (0, 45, -45):
        part.box((x0, 8 + reach - thick, 8 - size / 2), (x1, 8 + reach, 8 + size / 2), paint, rot=('x', turn, (8, 8, 8)) if turn else None)


def source(b):
    shell = b.ring(10, 1, *SOURCE, titanium.facet(0), 'x', inner=dark_steel.dark(-2), close=(False, False))
    windows = [shell[1], shell[5], shell[6]]
    b.boxes = [box for box in b.boxes if not any(box is w for w in windows)]
    upper(b, lattice(titanium), 5, 0.6, *SOURCE, 10 * (2 ** 0.5 - 1))
    b.octagon(3, 5, 6, ceramic.facet(0), 'x')
    b.octagon(3, 10, 11, ceramic.facet(0), 'x')
    b.stub('north', 3.2, w=6, collar=8, length=1)


def dynamo(b):
    b.octagon(10, 11.6, 12.4, steel.facet(0), 'z')
    b.octagon(8.8, 12.4, 14.8, windings(), 'z')
    b.ring(10, 2, 14.8, 16, steel.facet(0), 'z', inner=dark_steel.dark(), ends=steel.lip())
    b.disc(6, 14.95, void(), 'z')


def light_sheet():
    """Four sprites of 128 pixels for the renderer, black adds no light: soft glow, star, coil windings and plain white."""
    n = 128
    yy, xx = np.mgrid[0:n, 0:n]
    x, y = (xx + 0.5) / n * 2 - 1, (yy + 0.5) / n * 2 - 1
    r = np.sqrt(x * x + y * y)
    edge = np.clip((1 - r) / 0.25, 0, 1)
    edge = edge * edge * (3 - 2 * edge)
    bell = lambda v, width: np.exp(-(v / width) ** 2)
    ray = lambda a, b: bell(a, 0.035) * bell(b, 0.36) + 0.5 * bell(a, 0.012) * bell(b, 0.5)
    sheet = np.ones((n * 2, n * 2))
    sheet[:n, :n] = bell(r, 0.42) * edge
    sheet[:n, n:] = bell(r, 0.13) + 0.75 * (ray(x, y) + ray(y, x)) * edge
    sheet[n:, :n] = np.array([1.0, 0.5, 1.0])[np.clip(xx * 3 // n, 0, 2)]
    out = Canvas(n * 2, n * 2)
    out.px[..., :3] = np.clip(sheet * 255 + 0.5, 0, 255).astype(np.uint8)[..., None]
    out.px[..., 3] = 255
    return out


def build(g):
    g.texture('effect/beam', light_sheet())
    m = Machine(g, 'ion_injector', particle=titanium.plate(bevel=0))
    b = m.part('block')
    base(b)
    column(b)
    source(b)
    dynamo(b)
    for x, z in POSTS:
        insulator(b, x, z, 2, 10.5)
    upper(m.part('glass', moving=True), glass(rim=False, alpha=40), 4.75, 0.05, 5.8, 10.2, 2.6)
    m.item('block', 'glass', extra=lambda i: i.shaft('z', 14, 16))
    m.state('horizontal')
    m.save()
    g.drop_self('ion_injector')
    g.name('block', 'ion_injector', 'Ion Injector')
    tip = lambda key, value: g.lang('block.atomworks.ion_injector.tooltip.' + key, value)
    tip('summary', 'Start of the _particle accelerator_. Put it into a closed ring of _Beam Pipes_ together with a _Collision Chamber_.')
    tip('condition1', 'When powered from the back')
    tip('behaviour1', 'Builds up the _beam energy_. More _speed_, a longer _ring_ and _cold magnets_ make the beam stronger.')
    tip('condition2', 'When the beam is strong enough')
    tip('behaviour2', 'Shoots one _projectile_, an item or a gas, at the target in the _Collision Chamber_.')
    for key, value in GOGGLES.items():
        g.lang('goggles.atomworks.' + key, value)
