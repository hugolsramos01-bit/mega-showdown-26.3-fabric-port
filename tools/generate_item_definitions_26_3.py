"""Bridge existing item models to 26.3 client-item definitions without replacing custom definitions."""
from pathlib import Path
import json

ROOT = Path(__file__).resolve().parents[1]
SOURCES = [ROOT / 'common/src/main/resources/assets/mega_showdown',
           ROOT / 'common/src/generated/assets/mega_showdown']
OUTPUT = ROOT / 'common/build/generated-item-definitions-26.3'

def generate():
    models, existing = {}, set()
    for source in SOURCES:
        for path in (source / 'models/item').rglob('*.json'):
            name = path.relative_to(source / 'models/item').with_suffix('').as_posix()
            json.loads(path.read_text(encoding='utf-8'))
            models[name] = path
        for path in (source / 'items').rglob('*.json'):
            existing.add(path.relative_to(source / 'items').with_suffix('').as_posix())
    if not {'mewtwonite_x', 'soul_dew'}.issubset(models):
        raise ValueError('Reported item models are missing from source inputs')
    if OUTPUT.resolve().parent != (ROOT / 'common/build').resolve():
        raise ValueError('Generated output escaped the intended build folder')
    for path in OUTPUT.rglob('*.json'):
        path.unlink()
    generated = []
    for name in sorted(models.keys() - existing):
        destination = OUTPUT / 'assets/mega_showdown/items' / (name + '.json')
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_text(json.dumps({'model': {'type': 'minecraft:model',
            'model': 'mega_showdown:item/' + name}}, indent=2) + '\n', encoding='utf-8')
        generated.append(name)
    report = ROOT / 'build/item-definitions-26.3.json'
    report.parent.mkdir(parents=True, exist_ok=True)
    report.write_text(json.dumps({'generated': generated, 'preserved_custom': sorted(existing)}, indent=2) + '\n')
    print(f'Generated {len(generated)} client item definitions; preserved {len(existing)} custom definitions')

if __name__ == '__main__':
    generate()
