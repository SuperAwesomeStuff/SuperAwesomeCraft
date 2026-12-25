#!/usr/bin/env python3
"""Mixes the necromancer's sounds as the game plays them together, so that you can hear one without starting the game.

  python tools/necromancer/listen.py <folder for the .wav files>

Reads sounds.json and the game's own recordings, which Gradle has already downloaded. The mixes are only for listening: they
have the game's recordings in them, so never put them in the mod. Needs numpy and soundfile.
"""
import json
import sys
from pathlib import Path
import numpy as np
import soundfile

ROOT = Path(__file__).parents[2]
GAME = Path.home() / ".gradle/caches/fabric-loom/assets"
OURS = json.loads((ROOT / "mod/src/main/resources/assets/superawesomecraft/sounds.json").read_text())
SR, TICK = 44100, 0.05
# What follows what in a real attack, in seconds: HexCircle.FUSE and PiglinNecromancer.Cast.
ATTACKS = {
    "attack_hex": [("hex_cast", 0), ("hex_fuse", 14 * TICK), ("hex_blast", 66 * TICK)],
    # All three of the last wave.
    "attack_beam": [("beam_charge", 0), ("beam_fire", 34 * TICK), ("beam_hit", 34 * TICK), ("beam_again", 63 * TICK), ("beam_fire", 79 * TICK), ("beam_hit", 79 * TICK),
                    ("beam_again", 108 * TICK), ("beam_fire", 124 * TICK), ("beam_hit", 124 * TICK)],
    # PiglinNecromancer.tickDeath.
    "attack_death": [("death", 0), ("dying", 0), *(("burst", at * TICK) for at in range(1, 40, 9)), ("hex_cast", 40 * TICK), ("last_fuse", 40 * TICK), ("hex_fuse", 148 * TICK),
                     *(("sky_beam", at * TICK) for at in range(48, 200, 7)), ("last_blast", 200 * TICK), ("freed", 201 * TICK)],
}


def recording(index, name):
    file = index[f"minecraft/sounds/{name.removeprefix('minecraft:')}.ogg"]["hash"]
    sound, rate = soundfile.read(GAME / "objects" / file[:2] / file, always_2d=True)
    return sound.mean(1), rate


def layer(index, event):
    first = event["sounds"][0]
    sound, rate = recording(index, first["name"])
    at = np.arange(0, len(sound) - 1, first["pitch"] * rate / SR)
    return np.interp(at, np.arange(len(sound)), sound) * first["volume"]


def mix(parts):
    out = np.zeros(max(int(at * SR) + len(sound) for sound, at in parts))
    for sound, at in parts:
        out[int(at * SR):][:len(sound)] += sound
    return out / max(1, np.abs(out).max())


if __name__ == "__main__":
    out = Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    index = json.loads(max((GAME / "indexes").glob("*.json"), key=lambda p: p.stat().st_mtime).read_text())["objects"]
    layers = {}
    for name, event in OURS.items():
        layers.setdefault(name.removeprefix("entity.piglin_necromancer.").split(".")[0], []).append(layer(index, event))
    for name, sounds in layers.items():
        soundfile.write(out / f"{name}.wav", mix([(sound, 0) for sound in sounds]), SR)
    for name, steps in ATTACKS.items():
        soundfile.write(out / f"{name}.wav", mix([(sound, at) for step, at in steps for sound in layers[step]]), SR)
    print(f"{len(layers) + len(ATTACKS)} sounds in {out}")
