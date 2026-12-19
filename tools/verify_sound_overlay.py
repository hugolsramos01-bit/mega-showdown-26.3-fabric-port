"""Check the revised Mega sound mapping against two reviewed release JARs."""
from __future__ import annotations

import argparse
import json
from pathlib import Path
from zipfile import ZipFile

SOUNDS = 'assets/cobblemon/sounds.json'
ROOT = Path(__file__).resolve().parents[1]


def canonical(value):
    return json.dumps(value, sort_keys=True, ensure_ascii=False)


def verify(base_jar: Path, previous_mega_jar: Path, candidate_path: Path) -> tuple[int, int]:
    with ZipFile(base_jar) as base, ZipFile(previous_mega_jar) as old:
        original = json.loads(base.read(SOUNDS))
        previous = json.loads(old.read(SOUNDS))
        candidate = json.loads(candidate_path.read_text(encoding='utf8'))
        shared = original.keys() & previous.keys()
        for key in shared:
            a, b = original[key], previous[key]
            a_sounds = {canonical(v) for v in a.get('sounds', [])}
            b_sounds = {canonical(v) for v in b.get('sounds', [])}
            if not b_sounds <= a_sounds or {k: v for k, v in a.items() if k != 'sounds'} != {k: v for k, v in b.items() if k != 'sounds'}:
                raise ValueError('Shared event is not a redundant subset: ' + key)
        expected = {key: value for key, value in previous.items() if key not in shared}
        if candidate != expected:
            raise ValueError('Candidate does not preserve exactly the Mega-only events')
        available = set(base.namelist()) | set(old.namelist())
        for key, event in candidate.items():
            for sound in event.get('sounds', []):
                if isinstance(sound, dict) and sound.get('type') == 'event':
                    continue
                sound_name = sound if isinstance(sound, str) else sound['name']
                resource = 'assets/cobblemon/sounds/' + sound_name.split(':', 1)[-1] + '.ogg'
                if resource not in available:
                    raise ValueError(f'{key} points to missing {resource}')
        return len(shared), len(expected)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--cobblemon-jar', type=Path, required=True)
    parser.add_argument('--previous-mega-jar', type=Path, required=True)
    parser.add_argument('--candidate', type=Path, default=ROOT / 'common/src/main/resources' / SOUNDS)
    args = parser.parse_args()
    removed, retained = verify(args.cobblemon_jar, args.previous_mega_jar, args.candidate)
    print(f'Validated {removed} redundant events removed and {retained} Mega-only events preserved')
