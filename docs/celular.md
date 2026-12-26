# Celular

`android/` é um app sem nenhuma biblioteca de fora. Ele usa o serviço de acessibilidade do Android, que avisa quando um app da lista abre. Só nessa hora ele confere o placar, então nada fica consultando a internet em segundo plano.

- **App da lista:** volta para a tela inicial.
- **Site da lista:** abre o placar no lugar, no mesmo navegador.
- Travado, ele pergunta ao Firebase toda vez que tu tenta abrir algo da lista, e avisa quando liberou. Liberado, pergunta no máximo uma vez por minuto. Sem internet, vale o último estado.

Precisa do Android 10 ou mais novo.

## Instalar

Com a depuração USB ligada e o celular no cabo:

```
cd android
JAVA_HOME=~/Android/jdk ANDROID_HOME=~/Android/Sdk GRADLE_USER_HOME=~/Android/gradle ./gradlew assembleDebug
~/Android/Sdk/platform-tools/adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Sem cabo, dá para mandar o APK para o celular e abrir. No Brasil o Android costuma barrar, por dois motivos:

- **Desenvolvedor não verificado:** nas opções do desenvolvedor, liga a instalação de apps de desenvolvedores não verificados. O Android faz esperar 24 horas, uma vez só.
- **Play Protect:** pode bloquear app de fora que usa acessibilidade. Pausa a verificação na Play Store só durante a instalação e liga de novo logo depois.

O APK precisa sair sempre do mesmo computador, porque a assinatura é a chave de teste dele (`~/.android/debug.keystore`). De outro, o Android pede para desinstalar antes.

No celular:

1. Abre o site no navegador, **Aparelhos** > **Ligar celular**. A configuração é copiada.
2. No app Corrida, **Colar configuração**.
3. **Ligar o serviço** e ativa o Corrida em acessibilidade. Se o Android recusar, abre as informações do app, menu de três pontos, **Permitir configurações restritas**, e tenta de novo.
4. Marca os apps que travam. Twitter, YouTube, Instagram e Pinterest travam sempre, inclusive as versões modificadas (ReVanced, Morphe). YouTube Music fica de fora.

Enquanto estiver travado, não dá para desmarcar um app.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `Vigia.java` | o serviço: percebe o app ou site e expulsa |
| `Placar.java` | lê o Firebase e guarda o último estado |
| `Conta.java` | a mesma conta do site e do PC |
| `Sites.java` | lista de sites |
| `Parecidos.java` | apps que travam sempre, pelo nome do pacote |
| `Tela.java` | a tela do app |

## Limites

- O endereço é lido na barra do navegador. Funciona no Fennec, Firefox e IronFox e no Chrome, Brave, Edge e Vivaldi. Se uma atualização mudar a barra, o bloqueio de sites para e o de apps continua. Os nomes estão no começo de `Vigia.java`.
- App instalado depois só é notado quando o Corrida é aberto de novo.
- Outros navegadores não são vistos. Dá para marcar o navegador inteiro na lista de apps.
- Dá para desligar o serviço nas configurações. A trava atrapalha o impulso, não é um cofre.
