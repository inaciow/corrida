import assert from 'node:assert/strict';
import { execFileSync } from 'node:child_process';
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import test from 'node:test';

const base = 'http://127.0.0.1:8787';
const docs = `${base}/v1/projects/demo-corrida/databases/(default)/documents`;
const b64 = o => Buffer.from(JSON.stringify(o)).toString('base64url');
const token = (uid, email, tipo = 'google.com') => `${b64({ alg: 'none' })}.${b64({
  sub: uid, user_id: uid, email, aud: 'demo-corrida', iss: 'https://securetoken.google.com/demo-corrida',
  iat: 1, exp: 4e9, firebase: { sign_in_provider: tipo }
})}.`;

const valor = v => typeof v === 'string' ? { stringValue: v }
  : typeof v === 'number' ? { doubleValue: v }
  : { mapValue: { fields: campos(v) } };
const campos = o => Object.fromEntries(Object.entries(o).map(([c, v]) => [c, valor(v)]));

const grava = async (quem, doc, dados, mascara) => (await fetch(`${docs}:commit`, {
  method: 'POST',
  headers: { Authorization: `Bearer ${quem}` },
  body: JSON.stringify({ writes: [{
    update: { name: `projects/demo-corrida/databases/(default)/documents/${doc}`, fields: campos(dados) },
    ...(mascara && { updateMask: { fieldPaths: mascara } }),
    ...(!/^(convites|aparelhos)/.test(doc) && { updateTransforms: [{ fieldPath: 'em', setToServerValue: 'REQUEST_TIME' }] })
  }] })
})).status;
const le = async (quem, doc) => {
  const r = await fetch(`${docs}/${doc}`, { headers: { Authorization: `Bearer ${quem}` } });
  return { status: r.status, ...(await r.json()) };
};

const eu = token('u1', 'eu@x.com');
const ana = token('u2', 'ana@x.com');
const estranho = token('u9', 'z@x.com');
const falso = token('u8', 'ana@x.com', 'password');
const kindle = token('k1', 'kindle@corrida.local', 'password');
const pessoa = nome => ({ nome, livros: {}, via: 'site' });

await grava('owner', 'convites/eu@x.com', {});
await grava('owner', 'convites/ana@x.com', {});
await grava('owner', 'aparelhos/k1', { dono: 'u1' });

test('convidados criam só o próprio perfil', async () => {
  assert.equal(await grava(eu, 'gente/u1', pessoa('Eu')), 200);
  assert.equal(await grava(ana, 'gente/u2', pessoa('Ana')), 200);
  assert.equal(await grava(eu, 'gente/u2', pessoa('Outra')), 403);
  assert.equal(await grava(eu, 'gente/u1', { ...pessoa('Eu'), extra: 'x' }), 403);
});

test('quem não foi convidado não lê nem escreve', async () => {
  for (const quem of [estranho, falso]) {
    assert.equal((await le(quem, 'gente/u1')).status, 403);
    assert.equal(await grava(quem, 'gente/u9', pessoa('Z')), 403);
    assert.equal(await grava(quem, 'convites/z@x.com', {}), 403);
  }
  assert.equal((await fetch(`${docs}/gente/u1`)).status, 403);
});

test('o aparelho só mexe nos livros do dono', async () => {
  assert.equal(await grava(kindle, 'gente/u1', { via: 'kindle' }, ['via']), 200);
  assert.equal(await grava(kindle, 'gente/u1', { nome: 'X', via: 'kindle' }, ['nome', 'via']), 403);
  assert.equal(await grava(kindle, 'gente/u2', { via: 'kindle' }, ['via']), 403);
  assert.equal(await grava(kindle, 'regra/atual', { quem: 'u1', contra: 'u2', fator: 0.1, por: 'k' }), 403);
  assert.equal((await le(kindle, 'gente/u2')).status, 200);
});

test('quem já entrou convida e liga aparelhos só para si', async () => {
  assert.equal(await grava(eu, 'convites/novo@x.com', {}), 200);
  assert.equal(await grava(eu, 'convites/Maiuscula@x.com', {}), 403);
  assert.equal(await grava(eu, 'convites/cheio@x.com', { a: 'b' }), 403);
  assert.equal((await le(eu, 'convites/novo@x.com')).status, 403);
  assert.equal(await grava(ana, 'aparelhos/k2', { dono: 'u2' }), 200);
  assert.equal(await grava(ana, 'aparelhos/k3', { dono: 'u1' }), 403);
  assert.equal(await grava(ana, 'aparelhos/k1', { dono: 'u2' }), 403);
  assert.equal(await grava(kindle, 'convites/z@x.com', {}), 403);
  assert.equal(await grava(kindle, 'aparelhos/k4', { dono: 'u1' }), 403);
});

test('a regra tem limites', async () => {
  const regra = { quem: 'u1', contra: 'u2', fator: 0.67, por: 'Ana' };
  assert.equal(await grava(ana, 'regra/atual', regra), 200);
  assert.equal(await grava(ana, 'regra/atual', { ...regra, fator: 0 }), 403);
  assert.equal(await grava(estranho, 'regra/atual', regra), 403);
});

test('o plugin do Kindle grava a largada e depois o avanço', async () => {
  const pasta = mkdtempSync(join(tmpdir(), 'corrida-'));
  writeFileSync(join(pasta, 'corrida.lua'), 'return { chave = "x", projeto = "demo-corrida", email = "e", senha = "s", dono = "u1", inicio = 2027 }');
  const livro = async () => (await le(eu, 'gente/u1')).fields.livros.mapValue.fields.k0a1b2c.mapValue.fields;
  const roda = (ano, pct) => execFileSync('luajit', ['testes/kindle.lua', pasta, base, kindle, ano, pct]);
  try {
    roda('2026', '0.28');
    let l = await livro();
    assert.deepEqual([l.de.doubleValue, l.ate.doubleValue, l.titulo.stringValue], [0.28, 0.28, 'Jogos Vorazes']);
    roda('2027', '0.4312');
    l = await livro();
    assert.deepEqual([l.de.doubleValue, l.ate.doubleValue], [0.28, 0.4312]);
  } finally {
    rmSync(pasta, { recursive: true });
  }
});

test('o script do PC lê o placar', async () => {
  await grava(ana, 'gente/u2', { livros: { m1: { titulo: 'B', de: 0, ate: 0.5 } }, via: 'site' }, ['livros', 'via']);
  const saida = execFileSync('python3', ['-B', '-c', `
from importlib.machinery import SourceFileLoader
pc = SourceFileLoader('corrida', 'pc/corrida').load_module()
real = pc.pede
pc.BANCO = pc.BANCO.replace('https://firestore.googleapis.com', '${base}')
pc.pede = lambda url, corpo=None, token=None: {'idToken': '${kindle}'} if 'signIn' in url else real(url, corpo, token)
print(pc.falta(*pc.busca({'chave': '', 'email': '', 'senha': '', 'projeto': 'demo-corrida'})))
`]).toString();
  assert.ok(Math.abs(Number(saida) - (0.67 * 0.5 - (0.4312 - 0.28))) < 1e-9);
});
