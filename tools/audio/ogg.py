"""Ogg Vorbis files that stay the same byte for byte as long as the sound stays the same.

The hash of the samples is stored as a comment in the file. When it still fits, the old file is used again,
so another version of the encoder on another computer does not change files either.
"""
import hashlib
import subprocess

import numpy as np

from .dsp import RATE

QUALITY = 5
TAG = b'synth='


def samples(x):
    return np.round(np.clip(x, -1, 1) * 32767).astype('<i2').tobytes()


def digest(pcm):
    return hashlib.sha256(b'q%d' % QUALITY + pcm).hexdigest()[:16]


def stored(payload):
    at = payload.find(TAG)
    return payload[at + len(TAG):at + len(TAG) + 16].decode('ascii', 'replace') if at >= 0 else None


def encode(x):
    pcm = samples(x)
    command = ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-f', 's16le', '-ar', str(RATE), '-ac', '1', '-i', 'pipe:0', '-map_metadata', '-1',
               '-c:a', 'libvorbis', '-q:a', str(QUALITY), '-flags:a', '+bitexact', '-fflags', '+bitexact', '-metadata', (TAG + digest(pcm).encode()).decode(), '-f', 'ogg', 'pipe:1']
    return subprocess.run(command, input=pcm, stdout=subprocess.PIPE, check=True).stdout


def decode(payload):
    command = ['ffmpeg', '-hide_banner', '-loglevel', 'error', '-i', 'pipe:0', '-f', 'f32le', '-ac', '1', 'pipe:1']
    return np.frombuffer(subprocess.run(command, input=payload, stdout=subprocess.PIPE, check=True).stdout, dtype='<f4').astype(float)
