const h = 36e5;
const eu = { uid: 'caio', email: 'demo@exemplo.com' };
const S = {
  gente: [
    { id: 'caio', nome: 'Caio', em: Date.now() - 2 * h, via: 'kindle', livros: {
      k1: { titulo: 'Jogos Vorazes', ate: 0.61, paginas: 400 },
      m1: { titulo: 'Dom Casmurro', ate: 1, paginas: 256 },
      m6: { titulo: 'Vidas Secas', ate: 0.25, paginas: 176 }
    } },
    { id: 'ana', nome: 'Ana', em: Date.now() - 26 * h, via: 'site', livros: {
      m2: { titulo: 'A Hora da Estrela', ate: 1, paginas: 88 },
      m3: { titulo: 'Torto Arado', ate: 0.9, paginas: 264 },
      m4: { titulo: 'Ensaio sobre a Cegueira', ate: 0.35, paginas: 312 }
    } },
    { id: 'bia', nome: 'Bia', em: Date.now() - 24 * 9 * h, via: 'site', livros: {
      m5: { titulo: 'O Alienista', ate: 0.4 }
    } }
  ],
  regra: { quem: 'caio', contra: 'ana', fator: 0.67, por: 'Ana', em: Date.now() - 50 * h }
};

let avisa;
const manda = () => avisa.dados(structuredClone(S));
const pessoa = uid => S.gente.find(p => p.id === uid);
const marca = uid => Object.assign(pessoa(uid), { em: Date.now(), via: 'site' });

export const liga = f => {
  avisa = f;
  entra();
};
export const entra = async () => {
  avisa.conta(eu);
  manda();
};
export const sai = async () => avisa.conta(null);
export const salvaLivro = async (uid, id, campos) => {
  Object.assign(marca(uid).livros[id] ??= {}, campos);
  manda();
};
export const tiraLivro = async (uid, id) => {
  delete marca(uid).livros[id];
  manda();
};
export const novoAparelho = async () => ({ email: 'demo@corrida.local', senha: 'demo' });
export const salvaRegra = async regra => {
  S.regra = { ...regra, em: Date.now() };
  manda();
};
