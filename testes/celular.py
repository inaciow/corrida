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
    return ','.join(f"{l['ate']}:{l.get('paginas', 0)}" for l in d.values())


class Celular(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        subprocess.check_call([BIN / 'javac', '-d', PASTA.name, AQUI / 'Celular.java', FONTE / 'Pessoa.java', FONTE / 'Regra.java', FONTE / 'Folga.java', FONTE / 'Endereco.java', FONTE / 'Parecidos.java'])

    def test_casos(self):
        for c in json.loads((AQUI / 'casos.json').read_text()):
            with self.subTest(c['nome']):
                falta, trava = roda(str(c['fator']), livros(c['quem']), livros(c['contra']))
                self.assertAlmostEqual(float(falta), c['falta'])
                self.assertEqual(trava == 'true', c['travado'])

    def test_sites(self):
        sim = ['x.com', 'https://m.youtube.com/watch?v=1', 'www.instagram.com/a', 'br.pinterest.com', 'old.reddit.com/r/a', 'www.tiktok.com', 'X.com/home', ' youtube.com. Pesquisar ou digitar endereço', 'https://www.youtube.com/watch?v=1. Buscar', 'krillion.exemplo', 'https://www.Krillion.exemplo/hoje?a=1#b', 'jogos.com/xadrez/1', 'outro.github.io']
        nao = ['netflix.com', 'fox.com', 'x.com.br', 'google.com/search?q=youtube.com', 'youtube', '', ' wikipedia.org. Pesquisar ou digitar endereço', 'inaciow.github.io/corrida', 'naokrillion.exemplo', 'jogos.com', 'jogos.com/xadrezinho']
        self.assertEqual(roda('site', *sim, *nao), ['true'] * len(sim) + ['false'] * len(nao))

    def test_folga(self):
        inicio = '2026-12-28T17:00:00Z'
        for agora, resta, usada in [
            (inicio, '1800', 'true'),
            ('2026-12-28T17:29:59Z', '1', 'true'),
            ('2026-12-28T17:30:00Z', '0', 'true'),
            ('2026-12-28T16:59:00Z', '0', 'true'),
            ('2026-12-29T02:59:00Z', '0', 'true'),
            ('2026-12-29T03:00:00Z', '0', 'false'),
        ]:
            with self.subTest(agora):
                self.assertEqual(roda('folga', inicio, agora), [resta, usada])

    def test_apps(self):
        sim = ['com.google.android.youtube', 'app.revanced.android.youtube', 'app.morphe.android.youtube', 'com.twitter.android', 'com.instagram.android', 'com.pinterest', 'com.zhiliaoapp.musically', 'com.vanced.android.youtube', 'app.morphe.android.reddit', 'com.facebook.katana', 'tv.twitch.android.app', 'com.hbo.hbonow', 'com.amazon.avod.thirdpartyclient', 'com.einnovation.temu']
        nao = ['com.google.android.apps.youtube.music', 'app.revanced.android.apps.youtube.music', 'com.snapchat.android', 'com.whatsapp', 'com.google.android.googlequicksearchbox', 'org.mozilla.fennec_fdroid']
        self.assertEqual(roda('app', *sim, *nao), ['true'] * len(sim) + ['false'] * len(nao))
        self.assertEqual(roda('categoria', 'com.jogo.qualquer', *nao[:4], 'org.telegram.messenger'), ['true'] + ['false'] * 5)


if __name__ == '__main__':
    unittest.main()
