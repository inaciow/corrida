import { cfg } from './cfg.js';
import { lidas, placar, semTotal, terminados, trava } from './conta.js';

const banco = await import(cfg.projectId && location.search !== '?demo' ? './banco.js' : './demo.js');
const $ = s => document.querySelector(s);
const S = { eu: null, gente: [], regra: null, aberto: new Set() };

const esc = t => String(t ?? '').replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const num = (n, casas) => n.toLocaleString('pt-BR', { maximumFractionDigits: casas });
const conta = (n, um, varios) => `${num(n, 0)} ${n === 1 ? um : varios}`;
const paginas = n => conta(n, 'página', 'páginas');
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
  if (!t) {
    $('#estado').innerHTML = '<h1>Corrida de leitura</h1><p>Falta escolher a regra, ali embaixo.</p>';
    return;
  }
  const { quem, contra, meta, falta, travado } = t;
  const saldo = travado
    ? `Para liberar: ${paginas(Math.ceil(falta - 1e-6))}.`
    : `De sobra: ${paginas(Math.floor(1e-6 - falta))}.`;
  $('#estado').innerHTML = `
    <h1 class="${travado ? 'travado' : 'livre'}">${esc(quem.nome)}: ${travado ? 'travado' : 'liberado'}</h1>
    <p>${saldo} Precisa de ${num(Math.ceil(meta - 1e-6), 0)} no total, ${num(S.regra.fator, 2)} × as de ${esc(contra.nome)}.</p>`;
};

const livroDela = l => `
  <li>
    <span>${esc(l.titulo)}</span>
    <small>${[
      l.ate >= 1 ? 'terminado' : pct(l.ate),
      l.paginas ? `${num(lidas(l), 0)} de ${paginas(l.paginas)}` : 'falta o total de páginas'
    ].join(' · ')}</small>
  </li>`;

const estante = p => {
  const lista = Object.values(p.livros).sort((a, b) => (a.ate >= 1) - (b.ate >= 1) || b.ate - a.ate);
  return lista.length ? `<ul>${lista.map(livroDela).join('')}</ul>` : '<p>Nenhum livro ainda.</p>';
};

const detalhe = p => [
  conta(terminados(p), 'livro terminado', 'livros terminados'),
  p.atras >= 0.5 && `${paginas(p.atras)} atrás`,
  semTotal(p) && `${conta(semTotal(p), 'livro', 'livros')} sem total de páginas, fora da conta`,
  `atualizado ${ha(p.em)}${p.via === 'kindle' ? ' pelo Kindle' : ''}`
].filter(Boolean).join(' · ');

const pintaPlacar = () => {
  $('#placar').innerHTML = placar(S.gente).map(p => `
    <li>
      <details data-pessoa="${esc(p.id)}" ${S.aberto.has(p.id) ? 'open' : ''}>
        <summary>
          <span class="topo"><span>${p.lugar}. <b>${esc(p.nome)}</b></span><span>${paginas(p.total)}</span></span>
          <span class="barra"><i style="width:${p.barra * 100}%"></i></span>
          <small>${detalhe(p)}</small>
        </summary>
        ${estante(p)}
      </details>
    </li>`).join('');
};

$('#placar').addEventListener('toggle', ({ target: d }) => {
  S.aberto[d.open ? 'add' : 'delete'](d.dataset.pessoa);
}, true);

const inteiro = (nome, titulo, valor, max) =>
  `<label>${titulo} <input name="${nome}" type="number" inputmode="numeric" min="${nome === 'total' ? 1 : 0}" max="${max}" step="1" value="${valor}" ${nome === 'total' ? 'required' : ''}></label>`;

const lugar = ({ ate = 0, paginas } = {}) => `
  ${inteiro('pagina', 'Página', paginas ? Math.round(ate * paginas) : '', paginas ?? 20000)}
  ${inteiro('total', 'Total', paginas ?? '', 20000)}
  <label>% <input name="pct" type="number" inputmode="decimal" min="0" max="100" step="any" value="${+(ate * 100).toFixed(1)}" required></label>`;

const acerta = ({ target: campo }) => {
  const f = campo.form;
  if (!f?.pagina || !['pagina', 'total', 'pct'].includes(campo.name)) return;
  const pagina = f.pagina.valueAsNumber;
  const total = f.total.valueAsNumber;
  f.pagina.max = total || 20000;
  if (campo.name === 'pct') {
    if (total && f.pct.value) f.pagina.value = Math.round(f.pct.valueAsNumber / 100 * total);
  } else if (total && f.pagina.value) {
    f.pct.value = +(pagina / total * 100).toFixed(1);
  }
  f.dataset.fonte = campo.name;
};

const lido = f => {
  const paginas = f.total.valueAsNumber;
  const porPagina = f.pagina.value && f.dataset.fonte !== 'pct';
  return { paginas, ate: porPagina ? f.pagina.valueAsNumber / paginas : f.pct.valueAsNumber / 100 };
};

const pintaLivros = () => {
  if ($('#livros').contains(document.activeElement)) return;
  const lista = Object.entries(meu()?.livros ?? {});
  const abertos = lista.filter(([, l]) => l.ate < 1);
  const lidos = lista.filter(([, l]) => l.ate >= 1);
  $('#livros').innerHTML = abertos.map(([id, l]) => `
    <form class="livro" data-id="${esc(id)}">
      <b>${esc(l.titulo)}</b>
      <div class="lugar">${lugar(l)}</div>
      <button hidden>Salvar</button>
      <button class="leve" type="button" data-acao="fim">Terminei</button>
      <button class="leve" type="button" data-acao="tira">Tirar</button>
      ${l.paginas ? '' : '<small class="falta">Põe o total de páginas. Sem ele, este livro não conta.</small>'}
      ${id[0] === 'k' ? '<small>O Kindle atualiza a % sozinho.</small>' : ''}
    </form>`).join('')
    + (lidos.length ? `<details><summary>Terminados (${lidos.length})</summary>${lidos.map(([id, l]) => `
      <form class="livro" data-id="${esc(id)}">
        <b>${esc(l.titulo)}</b>
        ${l.paginas ? '' : `<div class="lugar">${lugar(l)}</div>
        <button hidden>Salvar</button>
        <small class="falta">Põe o total de páginas. Sem ele, este livro só conta como terminado.</small>`}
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

const anda = (id, novo) => banco.salvaLivro(S.eu.uid, id, novo);

$('#google').onclick = () => tenta(banco.entra);
for (const b of document.querySelectorAll('.sair')) b.onclick = () => tenta(banco.sai);

const novoLugar = () => {
  $('#novo .lugar').innerHTML = lugar();
  delete $('#novo').dataset.fonte;
};
novoLugar();
document.addEventListener('input', acerta);

$('#novo').onsubmit = e => {
  e.preventDefault();
  const f = e.target;
  const { ate, paginas } = lido(f);
  tenta(async () => {
    await banco.salvaLivro(S.eu.uid, `m${Date.now().toString(36)}`, { titulo: f.titulo.value.trim(), ate, paginas });
    f.titulo.value = '';
    novoLugar();
  });
};

$('#livros').oninput = e => {
  e.target.form.querySelector('button').hidden = false;
};

$('#livros').onsubmit = e => {
  e.preventDefault();
  const { id } = e.target.dataset;
  const { ate, paginas } = lido(e.target);
  document.activeElement.blur();
  tenta(() => anda(id, { ate, paginas }));
};

$('#livros').onclick = e => {
  const acao = e.target.dataset.acao;
  if (!acao) return;
  const { id } = e.target.closest('form').dataset;
  const livro = meu().livros[id];
  e.target.blur();
  if (acao === 'fim') {
    const total = e.target.form.total;
    if (total.reportValidity()) tenta(() => anda(id, { ate: 1, paginas: total.valueAsNumber }));
  }
  if (acao === 'volta') tenta(() => anda(id, { ate: 0.99 }));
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
    baixa('corrida.lua', `return {\n${Object.entries(c).map(([k, v]) => `    ${k} = ${JSON.stringify(v)},\n`).join('')}}\n`);
    return 'Baixou corrida.lua, que vai em koreader/settings.';
  },
  pc: c => {
    baixa('corrida.json', JSON.stringify(c, null, 2) + '\n');
    return 'Baixou corrida.json. Agora: sudo pc/instala ~/Downloads/corrida.json';
  },
  celular: async c => {
    const texto = JSON.stringify(c);
    try {
      await navigator.clipboard.writeText(texto);
    } catch {
      prompt('Copia tudo isto e cola no app Corrida:', texto);
    }
    return 'Copiado. Agora toca em Colar configuração, no app Corrida.';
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
    pinta();
    mostra('app');
  }
});
