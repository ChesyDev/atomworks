"""Minimal NBT writer and helpers for structure files (game tests and Ponder scenes)."""
import gzip
import struct


class Int(int):
    pass


class Byte(int):
    pass


class Short(int):
    pass


class Long(int):
    pass


class Float(float):
    pass


class Double(float):
    pass


def _tag(value):
    if isinstance(value, bool) or isinstance(value, Byte):
        return 1
    if isinstance(value, Short):
        return 2
    if isinstance(value, Long):
        return 4
    if isinstance(value, int):
        return 3
    if isinstance(value, Double):
        return 6
    if isinstance(value, float):
        return 5
    if isinstance(value, str):
        return 8
    if isinstance(value, (list, tuple)):
        return 9
    if isinstance(value, dict):
        return 10
    raise TypeError(type(value))


def _payload(value):
    tag = _tag(value)
    if tag == 1:
        return struct.pack('>b', int(value))
    if tag == 2:
        return struct.pack('>h', value)
    if tag == 3:
        return struct.pack('>i', value)
    if tag == 4:
        return struct.pack('>q', value)
    if tag == 5:
        return struct.pack('>f', value)
    if tag == 6:
        return struct.pack('>d', value)
    if tag == 8:
        raw = value.encode()
        return struct.pack('>H', len(raw)) + raw
    if tag == 9:
        inner = _tag(value[0]) if value else 0
        return struct.pack('>bi', inner, len(value)) + b''.join(_payload(v) for v in value)
    return b''.join(struct.pack('>b', _tag(v)) + _payload(k) + _payload(v) for k, v in value.items()) + b'\x00'


def dump(root):
    return gzip.compress(struct.pack('>b', 10) + _payload('') + _payload(root), mtime=0)


class Structure:
    """Block grid. A state is 'mod:block' or ('mod:block', {'property': 'value'}) with optional block entity data."""

    def __init__(self, x, y, z):
        self.size = (x, y, z)
        self.blocks = {}

    def set(self, x, y, z, state, nbt=None):
        self.blocks[(x, y, z)] = (state if isinstance(state, tuple) else (state, {}), nbt)
        return self

    def fill(self, x0, y0, z0, x1, y1, z1, state):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, state)
        return self

    def bytes(self):
        palette, blocks = [], []
        for pos in sorted(self.blocks, key=lambda p: (p[1], p[2], p[0])):
            (name, properties), nbt = self.blocks[pos]
            entry = {'Name': name}
            if properties:
                entry['Properties'] = {k: str(v) for k, v in properties.items()}
            if entry not in palette:
                palette.append(entry)
            block = {'pos': list(pos), 'state': palette.index(entry)}
            if nbt:
                block['nbt'] = nbt
            blocks.append(block)
        return dump({'size': list(self.size), 'entities': [], 'blocks': blocks, 'palette': palette, 'DataVersion': 3465})
