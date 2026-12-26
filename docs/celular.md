# Celular

Ainda não existe. Este é o ponto de partida.

Falta travar no Android: Twitter, YouTube, Instagram, Pinterest e outros, tanto o app quanto o site.

O que já está pronto e serve aqui:

- a regra e o placar estão no Firebase, então o celular só precisa ler e fazer a mesma conta de `conta.js`;
- `testes/casos.json` serve para testar a conta nova;
- o acesso é igual ao do PC: uma conta `celular@corrida.local` e um documento em `aparelhos`.

Caminhos para comparar:

| Caminho | A favor | Contra |
|---|---|---|
| App próprio com serviço de acessibilidade | bloqueia por app, sem outro serviço | é o que tem mais código, e o Android pode matar o serviço |
| DNS com lista de bloqueio (NextDNS) | pega app e site | alguém precisa ligar e desligar a lista, e o PC nem sempre está ligado |
| App de bloqueio pronto | nenhum código | precisa aceitar comando de fora |
