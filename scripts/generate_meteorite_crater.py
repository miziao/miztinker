"""Export the meteorite crater's vanilla structure NBTs. Standard library only."""
import gzip
import json
import math
import random
import struct
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / 'src/main/resources/data/miztinker/structures/meteorite_crater'
RADIUS, EDGE, GROUND, CORE_Y = 13.5, 20, 12, 6
SEED = 518741903
MATERIALS = ['minecraft:gravel', 'minecraft:dirt', 'minecraft:coarse_dirt', 'minecraft:cobblestone']


def tag_type(value):
    return {int: 3, str: 8, list: 9, dict: 10}[type(value)]


def string(value):
    raw = value.encode('utf-8')
    return struct.pack('>H', len(raw)) + raw


def payload(value):
    if isinstance(value, int):
        return struct.pack('>i', value)
    if isinstance(value, str):
        return string(value)
    if isinstance(value, list):
        return bytes([tag_type(value[0]) if value else 0]) + struct.pack('>i', len(value)) + b''.join(payload(v) for v in value)
    return b''.join(bytes([tag_type(v)]) + string(k) + payload(v) for k, v in value.items()) + b'\0'


def save(name, size, blocks):
    names = sorted(set(blocks.values()))
    indices = {name: index for index, name in enumerate(names)}
    palette = [{'Name': name, **({'Properties': {'level': '0'}} if name == 'minecraft:water' else {})} for name in names]
    data = {
        'DataVersion': 3465, 'size': size, 'palette': palette,
        'blocks': [{'pos': list(pos), 'state': indices[name]} for pos, name in sorted(blocks.items(), key=lambda entry: (entry[0][1], entry[0][0], entry[0][2]))],
        'entities': [],
    }
    assert all(0 <= coordinate < size[axis] for pos in blocks for axis, coordinate in enumerate(pos))
    path = DEST / (name + '.nbt')
    path.write_bytes(gzip.compress(b'\x0a\0\0' + payload(data), mtime=0))
    return {'size': size, 'blocks': len(blocks), 'materials': dict(sorted(Counter(blocks.values()).items())), 'bytes': path.stat().st_size}


def build():
    rng = random.Random(SEED)
    impact, ejecta = {}, {}
    phase = rng.random() * math.tau
    for dx in range(-EDGE, EDGE + 1):
        for dz in range(-EDGE, EDGE + 1):
            x, z = dx + EDGE, dz + EDGE
            distance = math.hypot(dx, dz)
            if distance <= RADIUS:
                floor = math.floor(GROUND - 10 * (1 - distance * distance / (RADIUS * RADIUS)))
                for y in range(floor + 1, 48):
                    impact[x, y, z] = 'minecraft:air'
                impact[x, floor - 2, z] = impact[x, floor - 1, z] = 'minecraft:cobblestone'
                impact[x, floor, z] = rng.choice(MATERIALS)
            elif distance <= EDGE:
                rim = 2.8 * max(0, 1 - (distance - RADIUS) / 3)
                spokes = max(0, math.sin(math.atan2(dz, dx) * 7 + phase)) ** 4
                height = min(4, math.floor((rim + 2.5 * spokes * (EDGE - distance) / (EDGE - RADIUS)) * rng.uniform(0.55, 1.3)))
                if height > 0 or rng.random() > 0.65:
                    # Gravity offset -2 puts y=0 one block below the original surface.
                    ejecta[x, 0, z] = 'minecraft:cobblestone'
                    for h in range(height + 1):
                        ejecta[x, h + 1, z] = rng.choice(MATERIALS)
            for dy in range(-4, 5):
                if dx * dx + dy * dy + dz * dz <= 4.5 ** 2:
                    impact[x, CORE_Y + dy, z] = 'miztinker:meteorite_core' if dx == dy == dz == 0 else (
                        'minecraft:crying_obsidian' if rng.random() < 0.3 else 'minecraft:obsidian')
    assert impact[EDGE, CORE_Y, EDGE] == 'miztinker:meteorite_core'
    DEST.mkdir(parents=True, exist_ok=True)
    reports = {
        'impact': save('impact', [41, 48, 41], impact),
        'ejecta': save('ejecta', [41, 6, 41], ejecta),
    }
    report_dir = ROOT / 'build/reports/meteorite-crater'
    report_dir.mkdir(parents=True, exist_ok=True)
    (report_dir / 'templates.json').write_text(json.dumps(reports, indent=2), encoding='utf-8')
    print(json.dumps(reports, indent=2))


if __name__ == '__main__':
    build()
