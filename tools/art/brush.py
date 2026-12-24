"""Paints like a person with a pixel brush: uneven strokes in a few close tones. Blocks, ores, raw minerals and crystals use it.

A field is a random height map made of waves. It repeats after 16 pixels, so a texture made of it tiles without a seam.
Waves are (across, down, strength). Equal numbers give strokes from the lower left to the upper right.
"""
import math

import numpy as np

SIZE = 16
DIAGONAL = ((1, 1, 0.8), (2, 2, 1.0), (3, 2, 0.6), (2, 3, 0.6), (3, 3, 0.35), (4, 4, 0.2), (1, 2, 0.5), (2, 1, 0.5))
BROAD = ((1, 1, 1.0), (1, 2, 0.8), (2, 1, 0.6), (2, 2, 0.6), (3, 3, 0.2))
BLOTCHES = ((1, 1, 0.8), (1, -1, 0.8), (2, 0, 0.9), (0, 2, 0.9), (2, 1, 0.7), (1, -2, 0.7), (3, 1, 0.4), (2, -3, 0.4))
CHUNKS = ((2, 2, 1.0), (1, 2, 0.8), (2, 1, 0.8), (3, 2, 0.7), (2, 3, 0.7), (3, 1, 0.5), (3, -1, 0.5), (1, -3, 0.4), (4, 2, 0.3), (2, 4, 0.3))
SHARDS = ((3, 3, 1.0), (4, 3, 0.9), (3, 4, 0.9), (4, 2, 0.8), (2, 4, 0.8), (5, 4, 0.5), (4, 5, 0.5), (3, -2, 0.5), (2, -3, 0.5), (6, 3, 0.3))
NEEDLES = ((4, 1, 1.0), (3, 0, 0.8), (5, 1, 0.8), (4, -1, 0.7), (3, 1, 0.8), (6, 1, 0.4), (2, 2, 0.4), (4, 2, 0.5))
FLAKES = ((0, 3, 1.0), (1, 3, 0.9), (1, 4, 0.8), (0, 5, 0.6), (2, 3, 0.5), (1, -3, 0.5), (2, 5, 0.4))
GRAINS = ((4, 1, 0.8), (1, 4, 0.8), (4, -2, 0.8), (3, 4, 0.8), (5, 1, 0.7), (2, 5, 0.7), (4, 4, 0.6), (2, -4, 0.7), (5, -3, 0.5))


def field(seed, waves, spread=0.35):
    """Average 0, usual values from minus one to one."""
    rnd = np.random.default_rng(seed)
    y, x = np.mgrid[0:SIZE, 0:SIZE] + 0.5
    total = np.zeros((SIZE, SIZE))
    for across, down, strength in waves:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                share = strength * math.exp(-(dx * dx + dy * dy) / (2 * spread * spread + 1e-6)) if dx or dy else strength
                total += share * rnd.normal() * np.cos(2 * math.pi * ((across + dx) * x + (down + dy) * y) / SIZE + rnd.uniform(0, 2 * math.pi))
    return (total - total.mean()) / total.std()


def daylight(amount):
    """Lighter to the upper left."""
    y, x = np.mgrid[0:SIZE, 0:SIZE]
    return amount * (15 - (x + y)) / 15


def spread_tones(values, shares):
    """Gives every tone its share of the values, the lowest values get the first tone."""
    order, total = np.argsort(values, axis=None), sum(shares.values())
    result = np.zeros(order.size, int)
    start = part = 0
    for tone, share in sorted(shares.items()):
        part += share
        end = round(order.size * part / total)
        result[order[start:end]] = tone
        start = end
    return result.reshape(np.shape(values))


def runs(seed, length=SIZE, shortest=2, longest=4):
    """A broken line: zeros and ones in runs of a few pixels."""
    rnd = np.random.default_rng(seed)
    result, value = [], int(rnd.integers(2))
    while len(result) < length:
        result += [value] * int(rnd.integers(shortest, longest + 1))
        value = 1 - value
    return result[:length]
