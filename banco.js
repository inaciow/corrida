import { cfg } from './cfg.js';
import { deleteApp, initializeApp } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-app.js';
import { createUserWithEmailAndPassword, getAuth, GoogleAuthProvider, onAuthStateChanged, signInWithPopup, signOut } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-auth.js';
import { collection, deleteField, doc, getFirestore, onSnapshot, serverTimestamp, setDoc, updateDoc } from 'https://www.gstatic.com/firebasejs/13.5.1/firebase-firestore.js';

const app = initializeApp(cfg);
const auth = getAuth(app);
const fs = getFirestore(app);
const agora = () => ({ em: serverTimestamp(), via: 'site' });
const data = d => ({ ...d, em: d.em?.toMillis() });

export const entra = () => signInWithPopup(auth, new GoogleAuthProvider());
export const sai = () => signOut(auth);

export const liga = ({ conta, negado, erro, dados }) => {
  let solta = [];
  const falhou = e => e.code === 'permission-denied' ? negado() : erro(e);

  onAuthStateChanged(auth, eu => {
    solta.forEach(f => f());
    solta = [];
    conta(eu);
    if (!eu) return;
    solta = [
      onSnapshot(collection(fs, 'gente'), s => {
        const gente = s.docs.map(d => ({ id: d.id, ...data(d.data()) }));
        if (!s.metadata.fromCache && !gente.some(p => p.id === eu.uid)) {
          const nome = (eu.displayName || eu.email).split(/[ @]/)[0].slice(0, 40);
          setDoc(doc(fs, 'gente', eu.uid), { nome, livros: {}, ...agora() }).catch(falhou);
        }
        dados({ gente });
      }, falhou),
      onSnapshot(doc(fs, 'regra', 'atual'), s => dados({ regra: s.exists() ? data(s.data()) : null }), falhou)
    ];
  });
};

export const salvaLivro = (uid, id, campos) =>
  updateDoc(doc(fs, 'gente', uid), {
    ...Object.fromEntries(Object.entries(campos).map(([c, v]) => [`livros.${id}.${c}`, v])),
    ...agora()
  });

export const tiraLivro = (uid, id) =>
  updateDoc(doc(fs, 'gente', uid), { [`livros.${id}`]: deleteField(), ...agora() });

export const convida = email =>
  setDoc(doc(fs, 'convites', email), {});

export const novoAparelho = async dono => {
  const lado = initializeApp(cfg, 'aparelho');
  try {
    const conta = { email: `${crypto.randomUUID()}@corrida.local`, senha: crypto.randomUUID() };
    const { user } = await createUserWithEmailAndPassword(getAuth(lado), conta.email, conta.senha);
    await setDoc(doc(fs, 'aparelhos', user.uid), { dono });
    await signOut(getAuth(lado));
    return conta;
  } finally {
    await deleteApp(lado);
  }
};

export const salvaRegra = regra =>
  setDoc(doc(fs, 'regra', 'atual'), { ...regra, em: serverTimestamp() });
