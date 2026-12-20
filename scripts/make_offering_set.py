#!/usr/bin/env python3
"""Writes the sound of an offering set down on the altar: make_offering_set.py OUT.wav (standard library only)."""
import math
import random
import struct
import sys
import wave

RATE = 44100
SECONDS = 0.22
# One soft touch of wood on a thick table: frequency in Hz, share of the sound, decay in seconds.
MODES = [(410, 1.0, 0.034), (930, 0.38, 0.020), (1620, 0.14, 0.011)]
# Well under the moon blocks (-3 dBFS): six of these may follow one another.
PEAK = 10 ** (-9 / 20)


def main(path):
    noise = random.Random(11)
    out = []
    for i in range(int(RATE * SECONDS)):
        t = i / RATE
        # Two milliseconds to rise, so it is a touch and not a knock.
        rise = min(1.0, t / 0.002)
        tone = sum(a * math.sin(2 * math.pi * f * t) * math.exp(-t / d) for f, a, d in MODES)
        brush = noise.uniform(-1, 1) * 0.18 * math.exp(-t / 0.004)
        out.append(rise * (tone + brush))
    # Fade the last 20 ms so the file never ends on a step.
    fade = int(0.02 * RATE)
    for k in range(fade):
        out[-1 - k] *= k / fade
    top = max(abs(v) for v in out)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(struct.pack("<h", int(v / top * PEAK * 32767)) for v in out))


if __name__ == "__main__":
    main(sys.argv[1])
