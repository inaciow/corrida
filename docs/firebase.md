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

## O primeiro convite

Só quem tem convite entra, então o primeiro é feito à mão. No Firestore, aba **Dados**:

1. **Iniciar coleção**. ID da coleção: `convites`. Próxima.
2. Em **ID do documento**, o teu e-mail do Google, em minúsculas.
3. Apaga a linha de campo que aparece em branco e salva.

Daí em diante, quem já entrou convida pelo site, em **Convidar**. O perfil da pessoa é criado quando ela entra.

Para tirar alguém, apaga no Firestore o convite e o documento dela em `gente`.

Depois que as duas pessoas da aposta entrarem uma vez, abre **Regra** no site e escolhe quem trava, com quem compara e o fator.

## Aparelhos

Em **Aparelhos**, no site, cada botão cria uma conta só daquele aparelho e entrega a configuração pronta. O aparelho lê o placar e só mexe nos livros do dono.

Para desligar um aparelho, apaga o documento dele em `aparelhos` e o usuário em **Authentication**.

## O que fica guardado

```
convites/{email}      vazio, só precisa existir
aparelhos/{uid}       dono
regra/atual           quem, contra, fator, por, em
gente/{uid}           nome, em, via, livros
  livros.{id}         titulo, de, ate   (de 0 a 1)
```

Livro que veio do Kindle tem ID começando com `k`; livro adicionado no site, com `m`.
