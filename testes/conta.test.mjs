import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import test from 'node:test';
import { placar, semTotal, terminados, trava } from '../conta.js';

for (const c of JSON.parse(readFileSync(new URL('casos.json', import.meta.url)))) {
  test(c.nome, () => {
    const gente = [
      { id: 'q', nome: 'Q', livros: c.quem },
      { id: 'c', nome: 'C', livros: c.contra }
    ];
    const t = trava({ quem: 'q', contra: 'c', fator: c.fator }, gente);
    assert.ok(Math.abs(t.falta - c.falta) < 1e-9);
    assert.equal(t.travado, c.travado);
  });
}

test('sem regra não há trava', () => assert.equal(trava(null, []), null));

test('terminados e livros sem total', () => {
  const p = { livros: { a: { ate: 1, paginas: 100 }, b: { ate: 1 }, c: { ate: 0.99, paginas: 100 } } };
  assert.deepEqual([terminados(p), semTotal(p)], [2, 1]);
});

test('placar com empate', () => {
  const p = (id, ate) => ({ id, nome: id, livros: { a: { ate, paginas: 100 } } });
  assert.deepEqual(placar([p('a', 0.2), p('b', 0.5), p('c', 0.5)]).map(x => [x.id, x.lugar]), [['b', 1], ['c', 1], ['a', 3]]);
});
