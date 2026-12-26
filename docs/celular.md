# Celular

`android/` é um app sem nenhuma biblioteca de fora. Ele usa o serviço de acessibilidade do Android, que avisa quando um app da lista abre. Só nessa hora ele confere o placar, então nada fica consultando a internet em segundo plano.

- **App da lista:** volta para a tela inicial.
- **Site da lista:** abre o placar no lugar, no mesmo navegador.
- Se a última conferência tem mais de 1 minuto, ele pergunta de novo ao Firebase. Sem internet, vale o último estado.

Precisa do Android 10 ou mais novo.

## Instalar

Com a depuração USB ligada e o celular no cabo:

```
cd android
JAVA_HOME=~/Android/jdk ANDROID_HOME=~/Android/Sdk GRADLE_USER_HOME=~/Android/gradle ./gradlew assembleDebug
~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

No celular:

1. Abre o site no navegador, **Aparelhos** > **Ligar celular**. A configuração é copiada.
2. No app Corrida, **Colar configuração**.
3. **Ligar o serviço** e ativa o Corrida em acessibilidade. Se o Android recusar, abre as informações do app, menu de três pontos, **Permitir configurações restritas**, e tenta de novo.
4. Marca os apps que travam. Twitter, YouTube, Instagram e Pinterest já vêm marcados.

Enquanto estiver travado, não dá para desmarcar um app.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `Vigia.java` | o serviço: percebe o app ou site e expulsa |
| `Placar.java` | lê o Firebase e guarda o último estado |
| `Conta.java` | a mesma conta do site e do PC |
| `Sites.java` | lista de sites |
| `Tela.java` | a tela do app |

## Limites

- O endereço é lido na barra do navegador. Funciona no Firefox e IronFox e no Chrome, Brave, Edge e Vivaldi. Se uma atualização mudar a barra, o bloqueio de sites para e o de apps continua. Os nomes estão no começo de `Vigia.java`.
- Outros navegadores não são vistos. Dá para marcar o navegador inteiro na lista de apps.
- Dá para desligar o serviço nas configurações. A trava atrapalha o impulso, não é um cofre.
