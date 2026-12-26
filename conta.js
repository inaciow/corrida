const soma = (pessoa, valor) => Object.values(pessoa?.livros ?? {}).reduce((s, l) => s + valor(l), 0);

export const lidas = l => (l.ate ?? 0) * (l.paginas ?? 0);
export const total = pessoa => soma(pessoa, lidas);
export const terminados = pessoa => soma(pessoa, l => l.ate >= 1 ? 1 : 0);
export const semTotal = pessoa => soma(pessoa, l => l.paginas ? 0 : 1);

export const trava = (regra, gente) => {
  const quem = gente.find(p => p.id === regra?.quem);
  const contra = gente.find(p => p.id === regra?.contra);
  if (!quem || !contra) return null;
  const meta = regra.fator * total(contra);
  const falta = meta - total(quem);
  return { quem, contra, meta, falta, travado: falta > 1e-6 };
};

export const placar = gente => {
  const lista = gente
    .map(p => ({ ...p, total: total(p) }))
    .sort((a, b) => b.total - a.total || a.nome.localeCompare(b.nome));
  const topo = lista[0]?.total ?? 0;
  return lista.map(p => ({
    ...p,
    lugar: 1 + lista.filter(o => o.total > p.total).length,
    atras: topo - p.total,
    barra: topo ? p.total / topo : 0
  }));
};
