import { cfg, inicio } from './cfg.js';
import { placar, trava } from './conta.js';

const banco = await import(cfg.projectId ? './banco.js' : './demo.js');
const $ = s => document.querySelector(s);
const S = { eu: null, gente: [], regra: null };

const esc = t => String(t ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const num = (n, casas) => n.toLocaleString('pt-BR', { maximumFractionDigits: casas });
const livros = n => `${n.toLocaleString('pt-BR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ${n >= 2 ? 'livros' : 'livro'}`;
const pct = n => `${num(n * 100, 1)}%`;
const meu = () => S.gente.find(p => p.id === S.eu?.uid);

const ha = data => {
  if (!data) return 'agora';
  const h = Math.floor((Date.now() - data) / 36e5);
  if (h < 1) return 'há menos de 1 hora';
  if (h < 24) return `há ${h} ${h === 1 ? 'hora' : 'horas'}`;
  const d = Math.floor(h / 24);
  return `há ${d} ${d === 1 ? 'dia' : 'dias'}`;
};

const avisa = texto => {
  $('#aviso').textContent = texto;
  $('#aviso').hidden = !texto;
};

const mostra = tela => {
  for (const id of ['carga', 'entrar', 'app']) $(`#${id}`).hidden = id !== tela;
};

const tenta = async acao => {
  try {
    avisa('');
    await acao();
  } catch (e) {
    avisa(`Não deu certo: ${e.code ?? e.message}`);
  }
};

const pintaEstado = () => {
  const t = trava(S.regra, S.gente);
  const espera = Date.now() < inicio
    ? `<p>A corrida começa em ${inicio.toLocaleDateString('pt-BR')}. O que for lido até lá não entra no total.</p>`
    : '';
  if (!t) {
    $('#estado').innerHTML = '<h1>Corrida de leitura</h1><p>Falta escolher a regra, ali embaixo.</p>' + espera;
    return;
  }
  const { quem, contra, falta, travado } = t;
  const saldo = travado
    ? `Faltam ${pct(falta)} de um livro para liberar.`
    : `Sobram ${pct(-falta)} de um livro.`;
  $('#estado').innerHTML = `
    <h1 class="${travado ? 'travado' : 'livre'}">${esc(quem.nome)}: ${travado ? 'travado' : 'liberado'}</h1>
    <p>${saldo} Precisa de ${num(S.regra.fator, 2)} × o total de ${esc(contra.nome)}.</p>
    ${espera}`;
};

const pintaPlacar = () => {
  $('#placar').innerHTML = placar(S.gente).map(p => `
    <li>
      <div class="topo"><span>${p.lugar}. <b>${esc(p.nome)}</b></span><span>${livros(p.total)}</span></div>
      <div class="barra"><i style="width:${p.barra * 100}%"></i></div>
      <small>${p.atras > 0 ? `${livros(p.atras)} atrás · ` : ''}atualizado ${ha(p.em)}${p.via === 'kindle' ? ' pelo Kindle' : ''}</small>
    </li>`).join('');
};

const onde = l => l.paginas
  ? `<label>Estou na página <span><input name="ate" type="number" inputmode="numeric" min="0" max="${l.paginas}" step="1" value="${Math.round(l.ate * l.paginas)}" required> de ${l.paginas}</span></label>`
  : `<label>Estou em <span><input name="ate" type="number" inputmode="decimal" min="0" max="100" step="any" value="${+(l.ate * 100).toFixed(1)}" required> %</span></label>`;

const marca = (l, parte) => l.paginas ? `da página ${Math.round(parte * l.paginas)}` : `de ${pct(parte)}`;

const pintaLivros = () => {
  if ($('#livros').contains(document.activeElement)) return;
  const lista = Object.entries(meu()?.livros ?? {});
  const abertos = lista.filter(([, l]) => l.ate < 1);
  const lidos = lista.filter(([, l]) => l.ate >= 1);
  $('#livros').innerHTML = abertos.map(([id, l]) => `
    <form class="livro" data-id="${esc(id)}">
      <b>${esc(l.titulo)}</b>
      ${onde(l)}
      <button hidden>Salvar</button>
      <button class="leve" type="button" data-acao="fim">Terminei</button>
      <button class="leve" type="button" data-acao="tira">Tirar</button>
      ${id[0] === 'k' ? '' : `<button class="leve" type="button" data-acao="paginas">${l.paginas ? 'Mudar total' : 'Usar páginas'}</button>`}
      ${l.paginas ? `<small>${pct(l.ate)} do livro.</small>` : ''}
      ${l.de > 0 ? `<small>Conta a partir ${marca(l, l.de)}.</small>` : ''}
      ${id[0] === 'k' ? '<small>O Kindle atualiza sozinho.</small>' : ''}
    </form>`).join('')
    + (lidos.length ? `<details><summary>Terminados (${lidos.length})</summary>${lidos.map(([id, l]) => `
      <form class="livro" data-id="${esc(id)}">
        <b>${esc(l.titulo)}</b>
        <button class="leve" type="button" data-acao="volta">Voltar para lendo</button>
        <button class="leve" type="button" data-acao="tira">Tirar</button>
      </form>`).join('')}</details>` : '');
};

const pintaRegra = () => {
  const f = $('#regra');
  if (f.contains(document.activeElement)) return;
  for (const nome of ['quem', 'contra']) {
    f[nome].innerHTML = '<option value="">Escolher</option>'
      + S.gente.map(p => `<option value="${esc(p.id)}">${esc(p.nome)}</option>`).join('');
    f[nome].value = S.regra?.[nome] ?? '';
  }
  f.fator.value = S.regra?.fator ?? 0.67;
  const pode = !S.regra || [S.regra.quem, S.regra.contra].includes(S.eu.uid);
  for (const campo of f.elements) campo.disabled = !pode;
  $('#mudou').textContent = S.regra ? `Última mudança: ${S.regra.por}, ${ha(S.regra.em)}.` : '';
};

const pinta = () => {
  pintaEstado();
  pintaPlacar();
  pintaLivros();
  pintaRegra();
};

const anda = (id, ate) =>
  banco.salvaLivro(S.eu.uid, id, Date.now() < inicio ? { ate, de: ate } : { ate });

$('#google').onclick = () => tenta(banco.entra);
for (const b of document.querySelectorAll('.sair')) b.onclick = () => tenta(banco.sai);

const unidade = () => {
  const f = $('#novo');
  const paginas = f.paginas.valueAsNumber || null;
  $('#unidade').textContent = paginas ? 'páginas' : '%';
  f.de.max = paginas ?? 100;
};
$('#novo').paginas.oninput = unidade;

const mudaTotal = (id, l) => {
  const resposta = prompt('Quantas páginas o livro tem?', l.paginas ?? '');
  if (resposta === null) return;
  const paginas = Number(resposta);
  if (!Number.isInteger(paginas) || paginas < 1 || paginas > 20000) return avisa('O total de páginas precisa ser um número inteiro.');
  const escala = (l.paginas ?? paginas) / paginas;
  tenta(() => banco.salvaLivro(S.eu.uid, id, {
    paginas,
    ate: Math.min(1, l.ate * escala),
    de: Math.min(1, (l.de ?? 0) * escala)
  }));
};

$('#novo').onsubmit = e => {
  e.preventDefault();
  const f = e.target;
  const paginas = f.paginas.valueAsNumber || null;
  const de = f.de.valueAsNumber / (paginas ?? 100);
  tenta(async () => {
    await banco.salvaLivro(S.eu.uid, `m${Date.now().toString(36)}`, { titulo: f.titulo.value.trim(), de, ate: de, ...(paginas && { paginas }) });
    f.reset();
    unidade();
  });
};

$('#livros').oninput = e => {
  e.target.form.querySelector('button').hidden = false;
};

$('#livros').onsubmit = e => {
  e.preventDefault();
  const { id } = e.target.dataset;
  const ate = e.target.ate.valueAsNumber / (meu().livros[id].paginas ?? 100);
  document.activeElement.blur();
  tenta(() => anda(id, ate));
};

$('#livros').onclick = e => {
  const acao = e.target.dataset.acao;
  if (!acao) return;
  const { id } = e.target.closest('form').dataset;
  const livro = meu().livros[id];
  e.target.blur();
  if (acao === 'fim') tenta(() => anda(id, 1));
  if (acao === 'paginas') mudaTotal(id, livro);
  if (acao === 'volta') tenta(() => anda(id, 0.99));
  if (acao === 'tira' && confirm(`Tirar "${livro.titulo}"? O que foi lido nele deixa de contar.`)) {
    tenta(() => banco.tiraLivro(S.eu.uid, id));
  }
};

$('#regra').onsubmit = e => {
  e.preventDefault();
  const f = e.target;
  if (f.quem.value === f.contra.value) return avisa('Escolha duas pessoas diferentes.');
  document.activeElement.blur();
  tenta(() => banco.salvaRegra({
    quem: f.quem.value,
    contra: f.contra.value,
    fator: f.fator.valueAsNumber,
    por: meu().nome
  }));
};

const baixa = (nome, texto) => {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([texto]));
  a.download = nome;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 1000);
};

const entrega = {
  kindle: c => {
    const campos = { ...c, inicio: inicio.getFullYear() };
    baixa('corrida.lua', `return {\n${Object.entries(campos).map(([k, v]) => `    ${k} = ${JSON.stringify(v)},\n`).join('')}}\n`);
    return 'Baixou corrida.lua, que vai em koreader/settings.';
  },
  pc: c => {
    baixa('corrida.json', JSON.stringify(c, null, 2) + '\n');
    return 'Baixou corrida.json. Agora: sudo pc/instala ~/Downloads/corrida.json';
  },
  celular: async c => {
    await navigator.clipboard.writeText(JSON.stringify(c));
    return 'Copiado. Agora cola no app Corrida.';
  }
};

for (const b of document.querySelectorAll('[data-aparelho]')) {
  b.onclick = () => tenta(async () => {
    b.disabled = true;
    try {
      const conta = await banco.novoAparelho(S.eu.uid);
      $('#feito').textContent = await entrega[b.dataset.aparelho]({
        chave: cfg.apiKey, projeto: cfg.projectId, ...conta, dono: S.eu.uid
      });
    } finally {
      b.disabled = false;
    }
  });
}

banco.liga({
  conta: eu => {
    S.eu = eu;
    S.gente = [];
    S.regra = null;
    mostra(eu ? 'carga' : 'entrar');
  },
  erro: e => avisa(`Sem conexão com o placar: ${e.code}`),
  dados: novo => {
    Object.assign(S, novo);
    if (!meu()) return;
    mostra('app');
    pinta();
  }
});
