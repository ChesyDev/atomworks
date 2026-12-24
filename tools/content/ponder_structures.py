"""Structures and texts of the Ponder scenes in com.chesy.atomworks.ponder.

The Ponder camera looks from the north west. Machines face north or west and get their rotation from the south, the east or from below.
Every kinetic block gets its speed from a small copy of Create's rotation rules, so shafts, cogwheels and belts in a scene always fit together.
"""
import json
import re

from gen.generator import NS, ROOT, rl
from gen.nbt import Byte, Float, Structure

SCENES = ROOT / 'common/src/main/java/com/chesy/atomworks/ponder'
VECTORS = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
OPPOSITE = {'down': 'up', 'up': 'down', 'north': 'south', 'south': 'north', 'west': 'east', 'east': 'west'}
AXES = {'x': ('west', 'east'), 'y': ('down', 'up'), 'z': ('north', 'south')}


def axis_of(face):
    return next(axis for axis, faces in AXES.items() if face in faces)


def move(pos, face, count=1):
    return tuple(p + v * count for p, v in zip(pos, VECTORS[face]))


def block_pos(pos):
    return {'X': pos[0], 'Y': pos[1], 'Z': pos[2]}


def fluid_tag(fluid, amount):
    """Create on Fabric turns integer amounts from mB into droplets when it loads them, so one file fits both loaders."""
    return {'Fluid': {'id': rl(fluid), 'amount': amount}} if fluid else {}


class Stage(Structure):
    def __init__(self, x, y, z, plate=None, at=(0, 0)):
        super().__init__(x, y, z)
        self.wheels = {}
        self.pipes_open = {}
        self.pipes_glass = set()
        for i in range(plate or min(x, z)):
            for j in range(plate or min(x, z)):
                self.set(at[0] + i, 0, at[1] + j, 'minecraft:snow_block' if (i + j) % 2 else 'minecraft:white_concrete')

    def entity(self, pos, state, id, **nbt):
        return self.set(*pos, state, {'id': rl(id), **nbt})

    # Rotation

    def _wheel(self, pos, kind, axis, faces=None):
        self.wheels[pos] = (kind, axis, set(AXES[axis] if faces is None else faces))

    def shaft(self, x, y, z, axis, length=1):
        for i in range(length):
            pos = move((x, y, z), AXES[axis][1], i)
            self.entity(pos, ('create:shaft', {'axis': axis, 'waterlogged': 'false'}), 'create:simple_kinetic')
            self._wheel(pos, 'shaft', axis)
        return self

    def cog(self, x, y, z, axis):
        self._wheel((x, y, z), 'small', axis)
        return self.entity((x, y, z), ('create:cogwheel', {'axis': axis, 'waterlogged': 'false'}), 'create:simple_kinetic')

    def large(self, x, y, z, axis):
        self._wheel((x, y, z), 'large', axis)
        return self.entity((x, y, z), ('create:large_cogwheel', {'axis': axis, 'waterlogged': 'false'}), 'create:simple_kinetic')

    def motor(self, x, y, z, facing):
        self._wheel((x, y, z), 'shaft', axis_of(facing), [facing])
        return self.entity((x, y, z), ('create:creative_motor', {'facing': facing}), 'create:motor')

    def gearbox(self, x, y, z, axis):
        self._wheel((x, y, z), 'gearbox', axis, [f for f in VECTORS if f not in AXES[axis]])
        return self.entity((x, y, z), ('create:gearbox', {'axis': axis}), 'create:gearbox')

    def gauge(self, x, y, z, kind='speedometer', facing='north', along_first=False):
        """Gauge on a shaft, the dial looks to the facing."""
        axis = {'x': ('y', 'z'), 'y': ('x', 'z'), 'z': ('x', 'y')}[axis_of(facing)][0 if along_first else 1]
        self._wheel((x, y, z), 'shaft', axis)
        return self.entity((x, y, z), ('create:' + kind, {'facing': facing, 'axis_along_first': str(along_first).lower()}), 'create:' + kind)

    def machine(self, x, y, z, id, facing=None, shaft=None, tall=False, nbt=None, **properties):
        """One of our blocks. Shaft is a face, a list of faces or an axis for a shaft through the block."""
        if facing:
            properties['facing'] = facing
        if tall:
            properties['half'] = 'lower'
            self.set(x, y + 1, z, (rl(id), {**properties, 'half': 'upper'}))
        self.entity((x, y, z), (rl(id), properties), id, **(nbt or {}))
        if shaft:
            faces = list(AXES[shaft]) if shaft in AXES else [shaft] if isinstance(shaft, str) else list(shaft)
            self._wheel((x, y, z), 'shaft', axis_of(faces[0]), faces)
        return self

    def belt(self, start, end, speed=None, casing=False):
        """Belt that moves items from start to end. Without speed it has to be connected to a driven shaft."""
        facing = next(f for f in VECTORS if all((e > s) == (v > 0) and (e < s) == (v < 0) for s, e, v in zip(start, end, VECTORS[f])))
        length = sum(abs(e - s) for s, e in zip(start, end)) + 1
        axis = 'z' if axis_of(facing) == 'x' else 'x'
        for i in range(length):
            pos = move(start, facing, i)
            part = 'start' if i == 0 else 'end' if i == length - 1 else 'middle'
            nbt = {'IsController': Byte(i == 0), 'Controller': block_pos(start), 'Length': length, 'Index': i, 'Casing': 'ANDESITE' if casing else 'NONE'}
            if i == 0:
                nbt['Inventory'] = {'Items': [], 'PositiveOrder': Byte(1)}
            self.entity(pos, ('create:belt', {'facing': facing, 'part': part, 'slope': 'horizontal', 'casing': str(casing).lower(), 'waterlogged': 'false'}), 'create:belt', **nbt)
            self._wheel(pos, 'belt', axis, AXES[axis] if part != 'middle' else [])
            self.wheels[pos] += ((start, facing),)
        if speed:
            self.drive(*start, speed * self._belt_sign(facing))
        return self

    @staticmethod
    def _belt_sign(facing):
        """Sign of the shaft speed that moves items towards the facing of the belt."""
        return {'east': -1, 'west': 1, 'south': 1, 'north': -1}[facing]

    def drive(self, x, y, z, speed):
        """Gives the block a speed and passes it on to everything that is connected."""
        queue, seen = [((x, y, z), speed, None)], {}
        while queue:
            pos, value, source = queue.pop()
            if pos in seen:
                if abs(seen[pos] - value) > 1e-3:
                    raise ValueError('rotation conflict at %s: %s and %s' % (pos, seen[pos], value))
                continue
            seen[pos] = value
            for other in self.wheels:
                ratio = self._ratio(pos, other, source)
                if ratio:
                    queue.append((other, value * ratio, pos))
        for pos, value in seen.items():
            state, nbt = self.blocks[pos]
            nbt['Speed'] = Float(value)
            if self.wheels[pos][0] == 'belt' and self._belt_sign(self.wheels[pos][3][1]) * value < 0:
                raise ValueError('belt at %s moves the wrong way' % (pos,))
        return self

    def _ratio(self, a, b, source):
        kind, axis, faces = self.wheels[a][:3]
        kind2, axis2, faces2 = self.wheels[b][:3]
        diff = tuple(q - p for p, q in zip(a, b))
        face = next((f for f, v in VECTORS.items() if v == diff), None)
        if kind == 'belt' and kind2 == 'belt':
            return 1 if a != b and self.wheels[a][3] == self.wheels[b][3] else 0
        if face in faces and OPPOSITE.get(face) in faces2:
            return self._gearbox(a, face, source)
        side = {'x': 0, 'y': 1, 'z': 2}
        if kind == 'large' and kind2 == 'large' and axis != axis2:
            free = next(i for i in range(3) if i not in (side[axis], side[axis2]))
            if diff[free] == 0 and abs(diff[side[axis]]) == 1 and abs(diff[side[axis2]]) == 1:
                return -1 if (diff[side[axis]] > 0) != (diff[side[axis2]] > 0) else 1
            return 0
        if axis != axis2:
            return 0
        flat = [abs(d) for i, d in enumerate(diff) if i != side[axis]]
        if diff[side[axis]] != 0:
            return 0
        if {kind, kind2} == {'large', 'small'} and flat == [1, 1]:
            return -2 if kind == 'large' else -0.5
        if kind == kind2 == 'small' and sorted(flat) == [0, 1]:
            return -1
        return 0

    def _gearbox(self, pos, face, source):
        if self.wheels[pos][0] != 'gearbox' or source is None:
            return 1
        entry = next(f for f, v in VECTORS.items() if move(pos, f) == source)
        if axis_of(face) == axis_of(entry):
            return 1 if face == entry else -1
        positive = lambda f: f in ('up', 'south', 'east')
        return -1 if positive(face) == positive(entry) else 1

    # Fluids

    def tank(self, x, y, z, height=1, width=1, fluid=None, amount=0, window=True, creative=False):
        name = 'create:creative_fluid_tank' if creative else 'create:fluid_tank'
        for dy in range(height):
            for dx in range(width):
                for dz in range(width):
                    shape = 'plain'
                    if window and width == 1:
                        shape = 'window'
                    if window and width == 2:
                        shape = 'window_' + ('s' if dz else 'n') + ('e' if dx else 'w')
                    pos = (x + dx, y + dy, z + dz)
                    nbt = {'LastKnownPos': block_pos(pos)}
                    if pos == (x, y, z):
                        nbt.update(Window=Byte(window), Size=width, Height=height, TankContent=fluid_tag(fluid, amount), ForceFluidLevel=Byte(1))
                    else:
                        nbt['Controller'] = block_pos((x, y, z))
                    self.entity(pos, (name, {'bottom': str(dy == 0).lower(), 'top': str(dy == height - 1).lower(), 'shape': shape}), name, **nbt)
        return self

    def pipes(self, *path, glass=()):
        """Pipes along a path of positions. The first and the last one may be tanks or machines, they are left alone. Glass lists indexes of the path."""
        for i, pos in enumerate(path):
            for other in path[max(0, i - 1):i] + path[i + 1:i + 2]:
                steps = [abs(p - q) for p, q in zip(pos, other)]
                if sum(steps) != 1:
                    raise ValueError('pipe path has a gap between %s and %s' % (pos, other))
                face = next(f for f in VECTORS if move(pos, f) == other)
                if pos not in self.blocks or pos in self.pipes_open:
                    self.pipes_open.setdefault(pos, set()).add(face)
            if i in glass:
                self.pipes_glass.add(pos)
        for pos, faces in self.pipes_open.items():
            if pos in self.pipes_glass and len(faces) == 2 and len({axis_of(f) for f in faces}) == 1:
                self.entity(pos, ('create:glass_fluid_pipe', {'axis': axis_of(next(iter(faces))), 'alt': 'false', 'waterlogged': 'false'}), 'create:glass_fluid_pipe')
            else:
                self.entity(pos, ('create:fluid_pipe', {**{f: str(f in faces).lower() for f in VECTORS}, 'waterlogged': 'false'}), 'create:fluid_pipe')
        return self

    def pump(self, x, y, z, facing):
        """Put pumps before the pipes. They push fluids towards the facing."""
        self._wheel((x, y, z), 'small', axis_of(facing), [])
        return self.entity((x, y, z), ('create:mechanical_pump', {'facing': facing, 'waterlogged': 'false'}), 'create:mechanical_pump')

    def spout(self, x, y, z, fluid=None, amount=1000):
        return self.entity((x, y, z), 'create:spout', 'create:spout', ProcessingTicks=-1, Tanks=[{'TankContent': fluid_tag(fluid, amount), 'Level': level(amount / 1000 if fluid else 0)}])

    def drain(self, x, y, z):
        return self.entity((x, y, z), 'create:item_drain', 'create:item_drain')

    # Items and other parts

    def depot(self, x, y, z):
        return self.entity((x, y, z), 'create:depot', 'create:depot')

    def funnel(self, x, y, z, facing, extract=True, belt=False, kind='andesite'):
        """The facing points away from the block the funnel sits on."""
        if belt:
            state = ('create:%s_belt_funnel' % kind, {'facing': facing, 'shape': belt, 'powered': 'false', 'waterlogged': 'false'})
        else:
            state = ('create:%s_funnel' % kind, {'facing': facing, 'extracting': str(extract).lower(), 'powered': 'false', 'waterlogged': 'false'})
        return self.entity((x, y, z), state, 'create:funnel')

    def burner(self, x, y, z, heat='smouldering'):
        return self.entity((x, y, z), ('create:blaze_burner', {'blaze': heat, 'facing': 'north', 'waterlogged': 'false'}), 'create:blaze_heater', isCreative=Byte(1))

    def bytes(self):
        for pos, (state, nbt) in self.blocks.items():
            if any(not 0 <= p < s for p, s in zip(pos, self.size)):
                raise ValueError('%s at %s is outside of the structure' % (state[0], pos))
        return super().bytes()


def level(value):
    return {'Speed': Float(0.25), 'Target': Float(value), 'Value': Float(value), 'Force': Byte(1)}


def centrifuge():
    s = Stage(6, 4, 6, 5)
    s.machine(2, 2, 2, 'centrifuge', shaft='down')
    s.cog(2, 1, 2, 'y').large(3, 1, 3, 'y').large(3, 0, 4, 'z')
    s.drive(2, 1, 2, 64)
    return s


STAGES = [centrifuge]


def texts(g):
    """Create collects scene texts in a data generator. Here they are read from the Java files, one method is one scene."""
    literal = r'"((?:[^"\\]|\\.)*)"'
    unescape = lambda text: json.loads('"%s"' % text)
    for path in sorted(SCENES.rglob('*.java')):
        source = path.read_text()
        for name, title, info in re.findall(r'\btag\(\s*helper,\s*%s,\s*%s,\s*%s' % (literal, literal, literal), source):
            g.lang('%s.ponder.tag.%s' % (NS, name), unescape(title))
            g.lang('%s.ponder.tag.%s.description' % (NS, name), unescape(info))
        for body in re.split(r'\n    public static void ', source)[1:]:
            title = re.search(r'\.title\(\s*%s,\s*%s\)' % (literal, literal), body)
            if not title:
                continue
            key = '%s.ponder.%s.' % (NS, title.group(1))
            g.lang(key + 'header', unescape(title.group(2)))
            for i, text in enumerate(re.findall(r'\.text\(\s*%s' % literal, body)):
                g.lang(key + 'text_%d' % (i + 1), unescape(text))


def build(g):
    for stage in STAGES:
        g.binary('assets/%s/ponder/%s.nbt' % (NS, stage.__name__), stage().bytes())
    texts(g)
