# Firebase e site

Uma vez só, no navegador. O plano grátis basta e não pede cartão.

## Criar

1. Em <https://console.firebase.google.com>, cria um projeto (o Analytics pode ficar desligado).
2. **Firestore Database** > Criar banco de dados > modo de produção > `southamerica-east1`.
3. Na aba **Regras** do Firestore, troca tudo pelo conteúdo de `firestore.rules` e publica.
4. **Authentication** > Começar. Ativa **Google** e também **E-mail/senha** (é o login do Kindle e do PC).
5. **Authentication** > Configurações > Domínios autorizados: adiciona `inaciow.github.io`.
6. Engrenagem > Configurações do projeto > Seus apps > `</>`. Registra o app sem Hosting e copia `apiKey`, `authDomain`, `projectId` e `appId` para `cfg.js`.

Os valores do `cfg.js` não são segredo. Quem protege os dados são as regras.

## Ligar o site

No GitHub: Settings > Pages > Deploy from a branch > `main` / `(root)`. O site fica em <https://inaciow.github.io/corrida/>.

## Convidar alguém

No Firestore, cria um documento na coleção `convites`. O ID é o e-mail do Google da pessoa, em minúsculas. O documento pode ficar sem campos. Na próxima vez que ela abrir o site, o perfil é criado sozinho.

Para tirar alguém, apaga o convite e o documento dela em `gente`.

Depois que as duas pessoas da aposta entrarem uma vez, abre **Regra** no site e escolhe quem trava, com quem compara e o fator.

## Ligar o Kindle e o PC

Cada aparelho tem uma conta só dele, que só mexe nos livros do dono.

1. **Authentication** > Usuários > Adicionar usuário: `kindle@corrida.local`, com uma senha longa. Repete com `pc@corrida.local`.
2. No site, abre **Conta** e copia o teu código.
3. No Firestore, na coleção `aparelhos`, cria um documento para cada um. O ID é o UID do aparelho (aparece na lista de usuários), com um campo de texto `dono` valendo o teu código.

## O que fica guardado

```
convites/{email}      vazio, só precisa existir
aparelhos/{uid}       dono
regra/atual           quem, contra, fator, por, em
gente/{uid}           nome, em, via, livros
  livros.{id}         titulo, de, ate   (de 0 a 1)
```

Livro que veio do Kindle tem ID começando com `k`; livro adicionado no site, com `m`.
