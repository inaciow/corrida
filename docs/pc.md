# PC

A cada 15 minutos o systemd chama `corrida`, que lê o placar e trava ou libera. Entre uma chamada e outra não fica nada rodando.

## O que trava

| O quê | Como |
|---|---|
| Twitter, YouTube e Instagram, em qualquer navegador | linhas marcadas com `#corrida` no `/etc/hosts` |
| Janela anônima no Firefox e no LibreWolf | `DisablePrivateBrowsing` no `policies.json` de cada um |
| Steam | tira a permissão de execução de `/usr/bin/steam` e fecha a Steam aberta |

- **Com um jogo da Steam aberto, ela não fecha.** Sair no meio de uma partida de CS2 dá punição. Ela fecha na primeira conferência depois do jogo.
- A janela anônima só some, ou volta, quando o navegador é reaberto.
- Uma aba que já estava aberta pode durar alguns minutos, até a conexão cair.
- YouTube Music não está na lista. A lista é a variável `SITES`, em `pc/corrida`.
- Sem internet ou com o Firebase fora do ar, tudo fica como estava.

## Instalar

No site, abre **Aparelhos** > **Ligar PC**. Depois:

```
sudo pc/instala ~/Downloads/corrida.json
rm ~/Downloads/corrida.json
```

A configuração vai para `/etc/corrida.json`. Ela tem senha e não vai para o git. Depois de mudar o script, roda `sudo pc/instala` de novo, sem o arquivo.

## Usar

```
sudo corrida ver
sudo corrida
sudo corrida solta
sudo corrida folga
systemctl list-timers corrida.timer
journalctl -u corrida
```

`man corrida` explica cada um (precisa do `man-db`). `ver` só mostra a situação. Sem nada, aplica na hora. `solta` libera tudo, mas o timer trava de novo em até 15 minutos.

## Meia hora por dia

`sudo corrida folga` abre tudo por 30 minutos seguidos, uma vez por dia. No fim trava de novo sozinho, na hora certa e mesmo sem internet. Ler o que falta durante a folga também libera.

- Só funciona se estiver travado, para não gastar à toa.
- O navegador pode levar cerca de um minuto para perceber que os sites voltaram. A janela anônima só volta reabrindo o navegador.
- A hora em que a folga começou fica em `/var/lib/corrida.folga`. A duração é `MEIA_HORA`, em `pc/corrida`.
- Cada aparelho tem a sua: usar a do PC não gasta a do celular.

Para tirar de vez: `sudo pc/remove`.

Quem tem sudo sempre consegue desfazer. A trava atrapalha o impulso, não é um cofre.
