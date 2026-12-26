export const total = pessoa =>
  Object.values(pessoa?.livros ?? {})
    .reduce((soma, l) => soma + Math.max(0, (l.ate ?? 0) - (l.de ?? 0)), 0);

export const trava = (regra, gente) => {
  const quem = gente.find(p => p.id === regra?.quem);
  const contra = gente.find(p => p.id === regra?.contra);
  if (!quem || !contra) return null;
  const meta = regra.fator * total(contra);
  const falta = meta - total(quem);
  return { quem, contra, meta, falta, travado: falta > 1e-9 };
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
