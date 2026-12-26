import json
import os
import shutil
import stat
import tempfile
import unittest
from importlib.machinery import SourceFileLoader
from pathlib import Path
from unittest import mock

AQUI = Path(__file__).parent
RAIZ = Path(tempfile.mkdtemp())
os.environ['CORRIDA_RAIZ'] = str(RAIZ)
pc = SourceFileLoader('corrida', str(AQUI.parent / 'pc' / 'corrida')).load_module()

HOSTS = '127.0.0.1 localhost\n::1 localhost\n'
POLITICA = {'policies': {'DisableTelemetry': True}}


class Conta(unittest.TestCase):
    def test_casos(self):
        for c in json.loads((AQUI / 'casos.json').read_text()):
            with self.subTest(c['nome']):
                f = pc.falta(c['fator'], {'livros': c['quem']}, {'livros': c['contra']})
                self.assertAlmostEqual(f, c['falta'])
                self.assertEqual(f > 1e-9, c['travado'])


class Trava(unittest.TestCase):
    def setUp(self):
        for arq, texto in [
            (pc.HOSTS, HOSTS),
            (pc.STEAM, '#!/bin/sh\n'),
            (pc.CFG, '{}'),
            *[(p, json.dumps(POLITICA)) for p in pc.POLITICAS],
        ]:
            Path(arq).parent.mkdir(parents=True, exist_ok=True)
            Path(arq).write_text(texto)
        os.chmod(pc.STEAM, 0o755)

    def estado(self):
        return (
            Path(pc.HOSTS).read_text(),
            [json.loads(Path(p).read_text()) for p in pc.POLITICAS],
            stat.S_IMODE(os.stat(pc.STEAM).st_mode),
        )

    def test_vai_e_volta(self):
        antes = self.estado()
        pc.aplica(True)
        pc.aplica(True)
        hosts, politicas, modo = self.estado()
        self.assertTrue(hosts.startswith(HOSTS))
        self.assertEqual(hosts.count(pc.MARCA), 2)
        self.assertIn(' www.youtube.com ', hosts)
        self.assertTrue(all(p['policies']['DisablePrivateBrowsing'] for p in politicas))
        self.assertEqual(modo, 0o644)
        pc.aplica(False)
        self.assertEqual(self.estado(), antes)

    def test_sem_internet_fica_como_estava(self):
        for trava in (True, False):
            pc.aplica(trava)
            antes = self.estado()
            with mock.patch.object(pc, 'busca', side_effect=OSError), mock.patch('sys.argv', ['corrida']):
                self.assertRaises(SystemExit, pc.main)
            self.assertEqual(self.estado(), antes)


if __name__ == '__main__':
    try:
        unittest.main()
    finally:
        shutil.rmtree(RAIZ)
