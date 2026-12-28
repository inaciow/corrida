# Corrida de leitura

Um placar de leitura entre amigos com uma aposta: quem ficou para trás perde YouTube, Twitter, Instagram e Steam até voltar a ler.

```
Kindle (KOReader) ──┐
                    ├──> Firebase ──> PC e celular travam ou liberam
site (à mão) ───────┘        └──────> site mostra o placar
```

Não há servidor próprio. O Firebase guarda os dados e cada parte fala direto com ele.

## Como a conta funciona

- O placar é em páginas: cada livro vale `ate × paginas`, a porcentagem lida vezes o total de páginas. Assim o Kindle, que só sabe a porcentagem, e o livro de papel contam igual.
- Livro sem total de páginas não soma nada, e o site avisa. O Kindle manda o total junto.
- Livros terminados (`ate` = 1) aparecem no placar, mas não mexem na trava.
- O que já tinha sido lido antes de entrar na corrida também conta.
- Trava quando `páginas de quem trava < fator × páginas da outra pessoa`. As duas pessoas e o fator são escolhidos no site.
- No site, página, total e porcentagem se atualizam entre si.
- Tocar no nome de alguém, no site ou no app, mostra os livros da pessoa.
- Travado, cada aparelho tem meia hora de folga por dia, de uma vez só.
- As outras pessoas entram no placar, mas não mexem na trava.

A conta está escrita três vezes: `conta.js` (site), `pc/corrida` (PC) e `Pessoa.java` com `Regra.java` (celular). As três passam pelos mesmos exemplos, em `testes/casos.json`. Se mudar uma, muda as outras.

## O que tem em cada lugar

| Arquivo | O que faz |
|---|---|
| `index.html`, `estilo.css` | a página |
| `app.js` | desenha a tela e responde aos botões |
| `conta.js` | total, placar e trava, sem nada de tela |
| `banco.js` | login do Google e Firebase |
| `demo.js` | dados de mentira, usados com `?demo` ou com `cfg.js` vazio |
| `sw.js` | faz o navegador sempre buscar a versão nova do site |
| `cfg.js` | dados do projeto do Firebase |
| `firestore.rules` | quem pode ler e escrever o quê |
| `kindle/corrida.koplugin` | plugin do KOReader que manda a porcentagem |
| `pc/` | script que trava o PC e o timer que o chama |
| `android/` | app que trava o celular |
| `testes/` | testes de tudo isso |

## Guias

1. [Firebase e site](docs/firebase.md): fazer primeiro
2. [PC](docs/pc.md)
3. [Kindle](docs/kindle.md)
4. [Celular](docs/celular.md)

## Mexer no site

```
python3 -m http.server
```

Abre `http://localhost:8000`. Com `?demo` no endereço, a página usa dados de mentira, sem login: <https://inaciow.github.io/corrida/?demo>. Não há build nem dependência para instalar.

## Testes

```
node --test testes/conta.test.mjs
python3 -B testes/pc.py
JAVA_HOME=~/Android/jdk python3 -B testes/celular.py
```

O teste das regras, do plugin e da leitura do PC precisa do emulador do Firestore (um `.jar` do Google) e de Java 25:

```
java -jar cloud-firestore-emulator.jar --host 127.0.0.1 --port 8787 --rules firestore.rules
node --test testes/regras.test.mjs
```

O link do `.jar` está em [`downloadableEmulatorInfo.json`](https://github.com/firebase/firebase-tools/blob/master/src/emulator/downloadableEmulatorInfo.json), no repositório do firebase-tools.

## O que falta

Em 27/12/2026 o site está no ar, o Kindle manda o progresso e o celular trava.

- [ ] Atualizar o plugin no Kindle. O que está lá manda a porcentagem, mas ainda não o total de páginas
- [ ] Instalar a trava no laptop, e ver a primeira trava de verdade no PC
- [ ] Refazer o visual do site com a designer
- [ ] Pôr o app 1.2, com a meia hora por dia, no celular
- [x] Trava instalada no PC (28/12/2026)
- [x] App 1.1 no celular, com a trava funcionando (27/12/2026)
