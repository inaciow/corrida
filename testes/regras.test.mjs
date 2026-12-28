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
    ...(!/^aparelhos/.test(doc) && { updateTransforms: [{ fieldPath: 'em', setToServerValue: 'REQUEST_TIME' }] })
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

await grava('owner', 'aparelhos/k1', { dono: 'u1' });

test('cada conta do Google cria só o próprio perfil', async () => {
  assert.equal(await grava(eu, 'gente/u1', pessoa('Eu')), 200);
  assert.equal(await grava(ana, 'gente/u2', pessoa('Ana')), 200);
  assert.equal(await grava(eu, 'gente/u2', pessoa('Outra')), 403);
  assert.equal(await grava(eu, 'gente/u1', { ...pessoa('Eu'), extra: 'x' }), 403);
});

test('sem conta do Google não lê nem escreve', async () => {
  assert.equal((await le(falso, 'gente/u1')).status, 403);
  assert.equal(await grava(falso, 'gente/u8', pessoa('Z')), 403);
  assert.equal((await fetch(`${docs}/gente/u1`)).status, 403);
});

test('o aparelho só mexe nos livros do dono', async () => {
  assert.equal(await grava(kindle, 'gente/u1', { via: 'kindle' }, ['via']), 200);
  assert.equal(await grava(kindle, 'gente/u1', { nome: 'X', via: 'kindle' }, ['nome', 'via']), 403);
  assert.equal(await grava(kindle, 'gente/u2', { via: 'kindle' }, ['via']), 403);
  assert.equal(await grava(kindle, 'regra/atual', { quem: 'u1', contra: 'u2', fator: 0.1, por: 'k' }), 403);
  assert.equal((await le(kindle, 'gente/u2')).status, 200);
});

test('cada um liga aparelhos só para si', async () => {
  assert.equal(await grava(ana, 'aparelhos/k2', { dono: 'u2' }), 200);
  assert.equal(await grava(ana, 'aparelhos/k3', { dono: 'u1' }), 403);
  assert.equal(await grava(ana, 'aparelhos/k1', { dono: 'u2' }), 403);
  assert.equal(await grava(kindle, 'aparelhos/k4', { dono: 'u1' }), 403);
});

test('só as duas pessoas da aposta mudam a regra', async () => {
  const regra = { quem: 'u1', contra: 'u2', fator: 0.67, por: 'Ana' };
  assert.equal(await grava(estranho, 'regra/atual', regra), 403);
  assert.equal(await grava(ana, 'regra/atual', regra), 200);
  assert.equal(await grava(eu, 'regra/atual', { ...regra, fator: 0.75 }), 200);
  assert.equal(await grava(estranho, 'regra/atual', { ...regra, contra: 'u9' }), 403);
  assert.equal(await grava(ana, 'regra/atual', { ...regra, fator: 0 }), 403);
  assert.equal(await grava(ana, 'regra/atual', regra), 200);
});

test('o plugin do Kindle manda as páginas uma vez e respeita a correção feita no site', async () => {
  const pasta = mkdtempSync(join(tmpdir(), 'corrida-'));
  writeFileSync(join(pasta, 'corrida.lua'), 'return { chave = "x", projeto = "demo-corrida", email = "e", senha = "s", dono = "u1" }');
  const livro = async (id = 'k0a1b2c') => (await le(eu, 'gente/u1')).fields.livros.mapValue.fields[id].mapValue.fields;
  const roda = (pct, pedidos, md5 = '0a1b2c') => execFileSync('luajit', ['testes/kindle.lua', pasta, base, kindle, pct, md5, pedidos]);
  try {
    roda('0.28', 3);
    let l = await livro();
    assert.deepEqual([l.ate.doubleValue, l.titulo.stringValue, l.paginas.doubleValue], [0.28, 'Jogos Vorazes', 374]);
    await grava(eu, 'gente/u1', { livros: { k0a1b2c: { paginas: 400 } }, via: 'site' }, ['livros.k0a1b2c.paginas', 'via']);
    roda('0.4312', 2);
    l = await livro();
    assert.deepEqual([l.ate.doubleValue, l.paginas.doubleValue], [0.4312, 400]);
    await grava(eu, 'gente/u1', { livros: { kffff: { titulo: 'C', ate: 0.1, paginas: 232 } }, via: 'site' }, ['livros.kffff', 'via']);
    roda('0.5', 3, 'ffff');
    l = await livro('kffff');
    assert.deepEqual([l.ate.doubleValue, l.paginas.doubleValue], [0.5, 232]);
  } finally {
    rmSync(pasta, { recursive: true });
  }
});

test('o script do PC lê o placar', async () => {
  await grava(ana, 'gente/u2', { livros: { m1: { titulo: 'B', ate: 0.5, paginas: 200 } }, via: 'site' }, ['livros', 'via']);
  const saida = execFileSync('python3', ['-B', '-c', `
from importlib.machinery import SourceFileLoader
pc = SourceFileLoader('corrida', 'pc/corrida').load_module()
real = pc.pede
pc.BANCO = pc.BANCO.replace('https://firestore.googleapis.com', '${base}')
pc.pede = lambda url, corpo=None, token=None: {'idToken': '${kindle}'} if 'signIn' in url else real(url, corpo, token)
print(pc.falta(*pc.busca({'chave': '', 'email': '', 'senha': '', 'projeto': 'demo-corrida'})))
`]).toString();
  assert.ok(Math.abs(Number(saida) - (0.67 * 100 - 0.4312 * 400 - 0.5 * 232)) < 1e-6);
});
