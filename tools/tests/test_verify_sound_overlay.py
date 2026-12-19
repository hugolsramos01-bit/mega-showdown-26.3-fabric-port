import json
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from verify_sound_overlay import SOUNDS, verify


class SoundOverlayTest(unittest.TestCase):
    def fixture(self, root):
        base, old, candidate = (root / n for n in ('base.jar', 'mega.jar', 'candidate.json'))
        common = {'sounds': [{'name': 'cobblemon:pokemon/base'}]}
        unique = {'sounds': [{'name': 'cobblemon:pokemon/mega'}]}
        with ZipFile(base, 'w') as jar:
            jar.writestr(SOUNDS, json.dumps({'base.cry': common}))
            jar.writestr('assets/cobblemon/sounds/pokemon/base.ogg', b'base')
        with ZipFile(old, 'w') as jar:
            jar.writestr(SOUNDS, json.dumps({'base.cry': common, 'mega.cry': unique}))
            jar.writestr('assets/cobblemon/sounds/pokemon/mega.ogg', b'mega')
        candidate.write_text(json.dumps({'mega.cry': unique}), encoding='utf8')
        return base, old, candidate

    def test_accepts_exact_unique_mappings(self):
        with tempfile.TemporaryDirectory() as tmp:
            self.assertEqual(verify(*self.fixture(Path(tmp))), (1, 1))

    def test_rejects_lost_mega_mapping(self):
        with tempfile.TemporaryDirectory() as tmp:
            base, old, candidate = self.fixture(Path(tmp))
            candidate.write_text('{}', encoding='utf8')
            with self.assertRaisesRegex(ValueError, 'Mega-only'):
                verify(base, old, candidate)

    def test_rejects_missing_mega_audio(self):
        with tempfile.TemporaryDirectory() as tmp:
            base, old, candidate = self.fixture(Path(tmp))
            with ZipFile(old, 'w') as jar:
                jar.writestr(SOUNDS, json.dumps({'base.cry': {'sounds': [{'name': 'cobblemon:pokemon/base'}]},
                                               'mega.cry': {'sounds': [{'name': 'cobblemon:pokemon/mega'}]}}))
            with self.assertRaisesRegex(ValueError, 'missing'):
                verify(base, old, candidate)


if __name__ == '__main__':
    unittest.main()
