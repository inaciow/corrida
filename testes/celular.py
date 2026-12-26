import json
import os
import subprocess
import tempfile
import unittest
from pathlib import Path

AQUI = Path(__file__).parent
FONTE = AQUI.parent / 'android/app/src/main/java/io/github/inaciow/corrida'
BIN = Path(os.environ['JAVA_HOME']) / 'bin' if 'JAVA_HOME' in os.environ else Path()
PASTA = tempfile.TemporaryDirectory()


def roda(*args):
    return subprocess.check_output(
        [BIN / 'java', '-cp', PASTA.name, 'io.github.inaciow.corrida.Celular', *args], text=True).split()


def livros(d):
    return ','.join(str(l['ate']) for l in d.values())


class Celular(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        subprocess.check_call([BIN / 'javac', '-d', PASTA.name, AQUI / 'Celular.java', FONTE / 'Conta.java', FONTE / 'Sites.java', FONTE / 'Parecidos.java'])

    def test_casos(self):
        for c in json.loads((AQUI / 'casos.json').read_text()):
            with self.subTest(c['nome']):
                falta, trava = roda(str(c['fator']), livros(c['quem']), livros(c['contra']))
                self.assertAlmostEqual(float(falta), c['falta'])
                self.assertEqual(trava == 'true', c['travado'])

    def test_sites(self):
        sim = ['x.com', 'https://m.youtube.com/watch?v=1', 'www.instagram.com/a', 'br.pinterest.com', 'X.com/home', ' youtube.com. Pesquisar ou digitar endereço', 'https://www.youtube.com/watch?v=1. Buscar']
        nao = ['netflix.com', 'fox.com', 'x.com.br', 'google.com/search?q=youtube.com', 'youtube', '', ' wikipedia.org. Pesquisar ou digitar endereço', 'inaciow.github.io/corrida']
        self.assertEqual(roda('site', *sim, *nao), ['true'] * len(sim) + ['false'] * len(nao))

    def test_apps(self):
        sim = ['com.google.android.youtube', 'app.revanced.android.youtube', 'app.morphe.android.youtube', 'com.twitter.android', 'com.instagram.android', 'com.pinterest']
        nao = ['com.google.android.apps.youtube.music', 'app.revanced.android.apps.youtube.music', 'com.snapchat.android', 'com.whatsapp', 'org.mozilla.fennec_fdroid']
        self.assertEqual(roda('app', *sim, *nao), ['true'] * len(sim) + ['false'] * len(nao))


if __name__ == '__main__':
    unittest.main()
