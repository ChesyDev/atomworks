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

    def flywheel(self, x, y, z, axis):
        self._wheel((x, y, z), 'shaft', axis)
        return self.entity((x, y, z), ('create:flywheel', {'axis': axis}), 'create:flywheel')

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
            self.entity((x, y + 1, z), (rl(id), {**properties, 'half': 'upper'}), 'upper_half')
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
            for other in self.wheels.keys() - {source}:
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


def lab(height=4, plate=5):
    """Base plate with one free row around it for the cogwheels that bring the power."""
    return Stage(plate + 2, height, plate + 2, plate, (1, 1))


def power(s, x, z=6, y=1, side=1, speed=64):
    """Cogwheel behind the plate, driven by a large one that is half below the ground."""
    return s.cog(x, y, z, 'z').large(x + side, y - 1, z, 'z').drive(x, y, z, speed)


def back_shaft(s, x=3, z=3, y=1, end=6, speed=64):
    """Shaft from the back to a machine. The first part is a cogwheel that can drive pumps around it."""
    s.cog(x, y, z, 'z')
    if end - z > 1:
        s.shaft(x, y, z + 1, 'z', end - z - 1)
    return power(s, x, end, y, speed=speed)


def side_line(s, x, y, z, flow, fluid=None, amount=0, height=2, to=(3, 1, 2)):
    """Pump next to the cogwheel behind a machine, with an elbow to the side of the machine and a tank at the end."""
    s.pump(x, y, z + 1, flow)
    s.tank(x, y, z + 3, height, fluid=fluid, amount=amount)
    return s.pipes(to, (x, y, z), (x, y, z + 1), (x, y, z + 2), (x, y, z + 3), glass=(3,))


def atmospheric_intake():
    s = lab()
    s.machine(3, 1, 2, 'atmospheric_intake', 'north', 'south')
    side_line(s, 2, 1, 2, 'south')
    return back_shaft(s)


def intake_sources():
    s = lab()
    s.machine(3, 1, 3, 'atmospheric_intake', 'north', 'south')
    s.set(3, 0, 2, 'atomworks:natural_gas_vent')
    s.pump(2, 1, 4, 'south').tank(2, 1, 5, 2)
    s.pipes((3, 1, 3), (2, 1, 3), (2, 1, 4), (2, 1, 5))
    return back_shaft(s, z=4)


def cryocooler():
    s = lab()
    s.machine(3, 1, 2, 'cryocooler', 'north', 'south')
    side_line(s, 4, 1, 2, 'north', 'air', 16000)
    side_line(s, 2, 1, 2, 'south')
    return back_shaft(s)


def distillation_column():
    s = lab(7)
    s.machine(3, 1, 2, 'distillation_base', 'north', 'south')
    for i in range(4):
        s.machine(3, 2 + i, 2, 'distillation_tray', level=i + 1, cap=str(i == 3).lower())
    side_line(s, 4, 1, 2, 'north', 'liquid_air', 14000)
    s.pump(3, 2, 3, 'south').tank(3, 2, 5, 2)
    s.pipes((3, 2, 2), (3, 2, 3), (3, 2, 4), (3, 2, 5), glass=(2,))
    return back_shaft(s)


def electrolyzer():
    s = lab(5)
    s.machine(3, 1, 2, 'electrolyzer', 'north', 'south', lit='false')
    side_line(s, 4, 1, 2, 'south')
    side_line(s, 2, 1, 2, 'south')
    s.pump(3, 2, 3, 'north').tank(3, 2, 5, 2, fluid='minecraft:water', amount=14000)
    s.pipes((3, 1, 2), (3, 2, 2), (3, 2, 3), (3, 2, 4), (3, 2, 5), glass=(3,))
    return back_shaft(s)


def centrifuge():
    s = lab(5)
    s.machine(3, 2, 3, 'centrifuge', shaft='down')
    s.gearbox(3, 1, 3, 'x')
    s.pump(3, 2, 4, 'north').tank(5, 1, 5, 2, fluid='bauxite_slurry', amount=12000)
    s.pipes((3, 2, 3), (3, 2, 4), (3, 2, 5), (4, 2, 5), (5, 2, 5), glass=(3,))
    s.funnel(2, 2, 3, 'west', belt='pushing')
    s.belt((2, 1, 5), (2, 1, 1))
    s.shaft(1, 1, 5, 'x').cog(0, 1, 5, 'x').large(0, 0, 4, 'x').drive(0, 1, 5, -32)
    return back_shaft(s, z=4)


def chemical_reactor():
    s = lab(6)
    s.machine(3, 2, 2, 'chemical_reactor', 'north', 'south', tall=True)
    s.set(3, 1, 2, 'atomworks:stainless_steel_casing')
    for x, fluid in ((4, 'nitrogen'), (2, 'hydrogen')):
        s.pump(x, 2, 3, 'north').tank(x, 1, 5, 2, fluid=fluid, amount=14000)
        s.pipes((3, 2, 2), (x, 2, 2), (x, 2, 3), (x, 2, 4), (x, 2, 5), glass=(3,))
    s.pump(3, 3, 3, 'south').tank(3, 3, 5, 2)
    s.pipes((3, 3, 2), (3, 3, 3), (3, 3, 4), (3, 3, 5), glass=(2,))
    return back_shaft(s, y=2)


def hot_machine(id):
    """Two blocks tall machine with argon from behind."""
    s = lab(5)
    s.machine(3, 1, 2, id, 'north', 'south', tall=True, lit='false')
    s.pump(3, 2, 3, 'north').tank(3, 2, 5, 2, fluid='argon', amount=14000)
    s.pipes((3, 2, 2), (3, 2, 3), (3, 2, 4), (3, 2, 5), glass=(2,))
    return s.cog(2, 1, 3, 'z')


def arc_furnace():
    return back_shaft(hot_machine('arc_furnace').belt((1, 1, 2), (2, 1, 2)))


def crystal_puller():
    s = hot_machine('crystal_puller').cog(1, 1, 3, 'z')
    s.entity((1, 1, 2), ('create:mechanical_saw', {'facing': 'up', 'axis_along_first': 'false', 'flipped': 'false'}), 'create:saw')
    s._wheel((1, 1, 2), 'shaft', 'z')
    return back_shaft(s)


def laser_etcher():
    s = lab(5)
    s.machine(3, 3, 3, 'laser_etcher', 'north', 'z')
    s.depot(3, 1, 1)
    s.belt((5, 1, 3), (1, 1, 3)).shaft(5, 1, 4, 'z', 2).cog(5, 1, 6, 'z')
    s.cog(3, 3, 4, 'z').cog(3, 2, 4, 'z').cog(3, 1, 4, 'z').shaft(3, 1, 5, 'z')
    return power(s, 3)


def gas_turbine():
    s = lab()
    s.machine(3, 1, 2, 'gas_turbine', 'north', 'south', lit='false')
    side_line(s, 4, 1, 2, 'north', 'hydrogen', 16000)
    side_line(s, 2, 1, 2, 'south')
    s.set(3, 2, 2, ('minecraft:lever', {'face': 'floor', 'facing': 'north', 'powered': 'false'}))
    s.cog(3, 1, 3, 'z').gauge(3, 1, 4, 'speedometer', 'up').gauge(3, 1, 5, 'stressometer', 'up')
    return power(s, 3, speed=128)


def accumulator():
    s = lab()
    s.machine(3, 1, 3, 'accumulator', shaft='x', axis='x')
    s.set(3, 2, 3, ('minecraft:lever', {'face': 'floor', 'facing': 'north', 'powered': 'false'}))
    s.shaft(4, 1, 3, 'x', 2).cog(6, 1, 3, 'x').large(6, 0, 4, 'x')
    s.shaft(2, 1, 3, 'x')
    s.entity((1, 1, 3), ('create:encased_fan', {'facing': 'west'}), 'create:encased_fan')
    s._wheel((1, 1, 3), 'shaft', 'x', ['east'])
    s.set(3, 1, 2, ('minecraft:comparator', {'facing': 'south', 'mode': 'compare', 'powered': 'false'}))
    s.set(3, 1, 1, ('minecraft:redstone_lamp', {'lit': 'false'}))
    return s.drive(6, 1, 3, 64)


def solar_array():
    s = lab()
    for x in (2, 4):
        s.gearbox(x, 1, 3, 'z')
        s.machine(x, 2, 3, 'solar_array', shaft='down')
    s.shaft(3, 1, 3, 'x')
    s.entity((1, 1, 3), ('create:cuckoo_clock', {'facing': 'west'}), 'create:cuckoo_clock')
    s._wheel((1, 1, 3), 'shaft', 'x', ['east'])
    return s.drive(3, 1, 3, 16)


def radioisotope_generator():
    s = lab(5)
    s.gearbox(3, 1, 3, 'z')
    for y in (2, 3):
        s.machine(3, y, 3, 'radioisotope_generator', shaft='y', heat=0)
    s.shaft(4, 1, 3, 'x', 2).cog(6, 1, 3, 'x').large(6, 0, 4, 'x')
    s.gauge(2, 1, 3, 'speedometer', 'north', along_first=True)
    s.entity((1, 1, 3), ('create:encased_fan', {'facing': 'west'}), 'create:encased_fan')
    s._wheel((1, 1, 3), 'shaft', 'x', ['east'])
    return s.drive(3, 1, 3, 32)


def fission_reactor():
    """Two cores with moderators behind them, a boiler on top and a steam engine on its side."""
    s = lab(6)
    for x in (4, 5):
        s.machine(x, 1, 3, 'fission_core')
        s.set(x, 1, 4, 'atomworks:graphite_moderator')
    s.tank(4, 2, 3, 2, 2, 'minecraft:water', 40000, window=False)
    s.blocks[(4, 2, 3)][1]['Boiler'] = {'Supply': Float(200), 'ActiveHeat': 0, 'PassiveHeat': Byte(0), 'Engines': 1, 'Whistles': 0, 'Update': Byte(0)}
    s.entity((3, 3, 3), ('create:steam_engine', {'face': 'wall', 'facing': 'west', 'waterlogged': 'false'}), 'create:steam_engine')
    s.entity((1, 3, 3), ('create:powered_shaft', {'axis': 'z', 'waterlogged': 'false'}), 'create:powered_shaft')
    s._wheel((1, 3, 3), 'shaft', 'z')
    s.flywheel(1, 3, 4, 'z')
    return s.drive(1, 3, 3, 64)


def fission_control():
    s = lab(5)
    s.machine(3, 1, 3, 'fission_core')
    for pos in ((4, 1, 3), (3, 1, 4)):
        s.set(*pos, 'atomworks:graphite_moderator')
    s.machine(2, 1, 3, 'control_rod_drive')
    s.entity((1, 1, 3), ('create:analog_lever', {'face': 'wall', 'facing': 'west'}), 'create:analog_lever', State=0, ChangeTimer=0)
    s.pump(3, 2, 4, 'north').tank(3, 1, 5, 2, fluid='minecraft:water', amount=16000)
    s.pipes((3, 1, 3), (3, 2, 3), (3, 2, 4), (3, 2, 5))
    s.cog(4, 2, 4, 'z').shaft(4, 2, 5, 'z')
    s.entity((3, 1, 2), ('minecraft:comparator', {'facing': 'south', 'mode': 'compare', 'powered': 'false'}), 'minecraft:comparator')
    s.entity((3, 1, 1), ('create:nixie_tube', {'double_face': 'floor', 'facing': 'west', 'waterlogged': 'false'}), 'create:nixie_tube')
    return power(s, 4, 6, 2)


def radiation():
    s = lab()
    s.machine(4, 1, 3, 'fission_core', glow=3)
    for pos in ((5, 1, 3), (4, 1, 4)):
        s.set(*pos, 'atomworks:graphite_moderator')
    for z in (2, 3, 4):
        s.set(2, 1, z, 'atomworks:lead_block')
        s.set(2, 2, z, 'atomworks:lead_glass')
    return s


def particle_accelerator():
    """Smallest ring that fits on the plate, 16 blocks long."""
    s = lab(3)
    corners = {(1, 1): 'south_east', (5, 1): 'south_west', (1, 5): 'north_east', (5, 5): 'north_west'}
    for (x, z), shape in corners.items():
        s.set(x, 1, z, ('atomworks:beam_pipe', {'shape': shape, 'legs': 'true'}))
    for i in (2, 4):
        for z in (1, 5):
            s.set(i, 1, z, ('atomworks:beam_pipe', {'shape': 'east_west', 'legs': 'true'}))
        for x in (1, 5):
            s.machine(x, 1, i, 'superconducting_magnet', axis='z', cold='false')
    for x in (1, 5):
        s.set(x, 1, 3, ('atomworks:beam_pipe', {'shape': 'north_south', 'legs': 'true'}))
    s.machine(3, 1, 1, 'collision_chamber', axis='x', lit='false')
    s.machine(3, 1, 5, 'ion_injector', 'north', 'south', lit='false')
    return power(s, 3, speed=256)


def fusion_reactor():
    """Loose blocks of the reactor from fusion.json, three pumps for fuel and coolant and a flywheel on the middle column."""
    s = lab(6, 11)
    names = {'V': 'fusion_vessel', 'G': 'fusion_glass', 'C': 'fusion_coil'}
    layers = json.loads((ROOT / 'common/src/main/resources/atomworks/fusion.json').read_text())['layers']
    for y, rows in enumerate(layers):
        for z, row in enumerate(rows):
            for x, key in enumerate(row):
                if key == 'K':
                    s.machine(x + 3, y + 1, z + 2, 'fusion_controller', 'north', 'north', formed='false')
                elif key in names:
                    s.set(x + 3, y + 1, z + 2, rl(names[key]))
    s.shaft(7, 2, 1, 'z').cog(7, 2, 0, 'z').large(8, 1, 0, 'z').drive(7, 2, 0, 128)
    s.shaft(7, 4, 6, 'y').flywheel(7, 5, 6, 'y').drive(7, 4, 6, 256)
    for z, fluid in ((4, 'deuterium'), (6, 'tritium'), (8, 'liquid_helium')):
        s.pump(2, 1, z, 'east').tank(1, 1, z, 2, fluid=fluid, amount=16000)
        s.pipes((1, 1, z), (2, 1, z), (3, 1, z))
        s.cog(2, 1, z + 1, 'x')
    s.shaft(1, 1, 9, 'x').cog(0, 1, 9, 'x').large(0, 0, 10, 'x')
    return s.drive(0, 1, 9, 64)


def bunsen_burner():
    s = lab(4, 3)
    s.machine(2, 1, 2, 'bunsen_burner', 'north', lit='true')
    s.set(3, 1, 2, ('minecraft:lever', {'face': 'floor', 'facing': 'north', 'powered': 'false'}))
    return s


def element_display():
    s = lab(5)
    for x in range(1, 6):
        for y in range(1, 4):
            s.set(x, y, 4, 'atomworks:lab_tiles')
    for x in (2, 3, 4):
        for y in (2, 3):
            s.machine(x, y, 3, 'element_display', 'north', face='wall', lit='false')
    return s


def canister():
    s = lab(5)
    s.depot(3, 1, 3).spout(3, 3, 3)
    s.pump(3, 3, 4, 'north').tank(3, 1, 5, 3, fluid='neon', amount=20000)
    s.pipes((3, 3, 3), (3, 3, 4), (3, 3, 5))
    s.cog(4, 3, 4, 'z').shaft(4, 3, 5, 'z')
    for z, gas in enumerate(('helium', 'neon', 'argon', 'krypton', 'xenon')):
        s.set(1, 1, z + 1, ('atomworks:%s_lamp' % gas, {'axis': 'y', 'lit': 'true', 'waterlogged': 'false'}))
    return power(s, 4, 6, 3)


def reactor_vessel():
    """A vessel of four blocks on every side with two cores. The left side has the pipes, so the front stays free for the controller."""
    s = lab(6, 6)
    low, high = (3, 1, 3), (6, 4, 6)
    for x in range(3, 7):
        for y in range(1, 5):
            for z in range(3, 7):
                edges = sum(p in (a, b) for p, a, b in zip((x, y, z), low, high))
                if edges:
                    window = edges == 1 and (z == 3 or x == 3)
                    s.set(x, y, z, 'atomworks:lead_glass' if window else 'atomworks:reactor_casing')
    s.machine(4, 2, 4, 'fission_core')
    s.machine(5, 2, 5, 'fission_core')
    s.set(5, 2, 4, 'atomworks:graphite_moderator')
    s.set(4, 2, 5, 'atomworks:graphite_moderator')
    s.machine(5, 3, 3, 'reactor_controller', 'north', formed='false')
    s.machine(3, 2, 5, 'reactor_port', connected='true')
    s.machine(3, 3, 4, 'reactor_port', connected='true')
    s.pump(2, 2, 5, 'east').pump(2, 3, 4, 'west')
    s.tank(1, 1, 5, 2, fluid='minecraft:water', amount=15000)
    s.tank(1, 1, 4, 3)
    s.cog(2, 2, 4, 'x').cog(2, 2, 6, 'x').large(2, 1, 7, 'x')
    return s.drive(2, 2, 6, 64)


def steam_turbine():
    """Three stages in a row, a cooling tower behind them and two pumps that share the cogwheels at the back."""
    s = lab(5, 6)
    for i, x in enumerate((2, 3, 4)):
        s.machine(x, 1, 2, 'steam_turbine', shaft='x', nbt={'Index': i, 'Stages': 3}, axis='x', first=str(i == 0).lower(), last=str(i == 2).lower())
    s.gauge(1, 1, 2, 'stressometer', 'north', along_first=True)
    s.machine(3, 1, 4, 'cooling_tower', 'north', 'south')
    s.cog(3, 1, 5, 'z').shaft(3, 1, 6, 'z')
    s.cog(5, 1, 3, 'z').shaft(5, 1, 4, 'z', 3).cog(5, 1, 7, 'z')
    s.pump(4, 1, 3, 'south').pump(2, 1, 5, 'south').pump(5, 2, 3, 'north')
    s.tank(5, 2, 4, 2, fluid='steam', amount=16000).tank(2, 1, 6, 2)
    s.pipes((4, 1, 3), (4, 1, 4), (3, 1, 4), (2, 1, 4), (2, 1, 5))
    s.pipes((5, 2, 3), (5, 2, 2), (4, 2, 2), (4, 1, 2))
    s.drive(2, 1, 2, 256)
    return power(s, 3, 7)


def spent_fuel():
    """Small pool with lead glass on the two sides that the camera sees."""
    s = lab(4)
    for x in range(1, 6):
        for z in range(1, 6):
            if x in (1, 5) or z in (1, 5):
                s.set(x, 1, z, 'atomworks:lead_glass' if x == 1 and z < 5 or z == 1 and x < 5 else 'atomworks:lead_block')
            elif z != 3 or x == 4:
                s.set(x, 1, z, ('minecraft:water', {'level': '0'}))
    for x in (2, 3):
        s.machine(x, 1, 3, 'spent_fuel_rack', waterlogged='false', glowing='false')
    return s


def breeding_blanket():
    s = lab()
    s.machine(4, 1, 3, 'fission_core')
    s.set(5, 1, 3, 'atomworks:graphite_moderator')
    s.machine(3, 1, 3, 'breeding_blanket')
    s.pump(3, 1, 4, 'south').tank(3, 1, 5, 2)
    s.cog(4, 1, 4, 'z').shaft(4, 1, 5, 'z')
    return power(s, 4)


def cryogenic_tank():
    s = lab()
    s.tank(2, 1, 3, 2, fluid='liquid_nitrogen', amount=16000).tank(2, 1, 4, 2)
    for y in (1, 2):
        s.machine(4, y, 3, 'cryogenic_tank', top=str(y == 2).lower(), bottom=str(y == 1).lower())
    return s


def cable(s, x, y, z, **sides):
    return s.set(x, y, z, ('atomworks:copper_cable', {**{f: 'none' for f in VECTORS}, **sides, 'cold': 'false'}))


def electricity():
    """Generator at the back left, the motor at the front, a battery and a cold tank next to the cables."""
    s = lab(5)
    s.machine(5, 1, 3, 'electric_generator', 'south', 'south')
    s.shaft(5, 1, 4, 'z', 2)
    cable(s, 4, 1, 3, east='plug', west='cable', north='plug')
    cable(s, 3, 1, 3, east='cable', west='plug', north='plug')
    s.machine(2, 1, 3, 'electric_motor', 'west', 'west').cog(1, 1, 3, 'x').drive(1, 1, 3, 64)
    s.machine(3, 1, 2, 'lithium_battery', 'north')
    s.machine(4, 1, 2, 'cryogenic_tank', top='true', bottom='true')
    return power(s, 5)


def control_room():
    s = lab(5)
    for x in range(1, 5):
        for y in (1, 2, 3):
            s.set(x, y, 4, 'atomworks:reactor_casing')
    s.machine(5, 1, 2, 'fission_core')
    for x, y, id in ((1, 2, 'control_gauge'), (2, 3, 'warning_light'), (4, 3, 'alarm_siren'), (3, 2, 'emergency_button')):
        s.machine(x, y, 3, id, 'north', active='false')
    return s


def waste_cask():
    """Cask in a cave, the two sides to the camera are open."""
    s = lab(5)
    s.machine(3, 1, 3, 'waste_cask', sealed='false', filled='false')
    for x in range(1, 6):
        for y in (1, 2):
            s.set(x, y, 5, 'minecraft:deepslate')
    for z in (2, 3, 4):
        for y in (1, 2):
            s.set(5, y, z, 'minecraft:deepslate')
    return s


def nuclear_bomb():
    s = lab(5)
    s.machine(3, 1, 3, 'nuclear_bomb', 'north', armed='false')
    for x in range(1, 6):
        for y in (1, 2):
            s.set(x, y, 5, 'minecraft:bricks')
    for z in (2, 3, 4):
        for y in (1, 2):
            s.set(5, y, z, 'minecraft:bricks')
    return s


STAGES = [electricity, control_room, waste_cask, nuclear_bomb, reactor_vessel, steam_turbine, spent_fuel, breeding_blanket, cryogenic_tank, atmospheric_intake, intake_sources, cryocooler, distillation_column, electrolyzer, centrifuge, chemical_reactor, arc_furnace, crystal_puller, laser_etcher,
          gas_turbine, accumulator, solar_array, radioisotope_generator, fission_reactor, fission_control, radiation, particle_accelerator, fusion_reactor,
          bunsen_burner, element_display, canister]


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
            if not body.split('(', 1)[1].startswith('SceneBuilder'):
                continue
            title = re.search(r'\.title\(\s*%s,\s*%s\)' % (literal, literal), body)
            found = re.findall(r'\.text\(\s*%s' % literal, body)
            if not title or len(found) != body.count('.text('):
                raise ValueError('%s: the title and all texts of %s have to be plain strings' % (path.name, body.split('(')[0]))
            key = '%s.ponder.%s.' % (NS, title.group(1))
            g.lang(key + 'header', unescape(title.group(2)))
            for i, text in enumerate(found):
                g.lang(key + 'text_%d' % (i + 1), unescape(text))


def build(g):
    for stage in STAGES:
        g.binary('assets/%s/ponder/%s.nbt' % (NS, stage.__name__), stage().bytes())
    texts(g)
