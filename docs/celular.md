# Celular

`android/` é um app sem nenhuma biblioteca de fora. Ele usa o serviço de acessibilidade do Android, que avisa quando um app da lista abre. Só nessa hora ele confere o placar, então nada fica consultando a internet em segundo plano.

- **App da lista:** abre o Corrida no lugar.
- **Site da lista:** abre o placar numa aba nova do mesmo navegador.
- Depois de fechar, ele olha de novo (meio segundo depois no app, dois no site). Se a pessoa voltou, fecha outra vez.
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
3. Confere a lista de apps. Redes, vídeos e jogos já vêm marcados.
4. **Ligar a trava** e ativa o Corrida em acessibilidade. Se o Android recusar, abre as informações do app, menu de três pontos, **Permitir configurações restritas**, e tenta de novo.

## Quais apps travam

- **Sempre:** Twitter, YouTube, Instagram e Pinterest, inclusive as versões modificadas (Vanced, ReVanced, Morphe). Não dá para desmarcar.
- **Já vêm marcados:** o que o Android classifica como jogo, rede social ou vídeo, e os nomes da lista `DISTRAI`.
- **Nunca vêm marcados:** Snapchat, mensagens e música (lista `NUNCA`).

As listas estão em `Parecidos.java`. Com a trava ligada e a leitura atrasada, não dá para desmarcar um app.

## Quais sites travam

- **Sempre:** as redes da lista `SEMPRE`, em `Endereco.java`.
- **Os teus:** em **Sites que travam**, no app. Pode ser o site inteiro (`exemplo.com`) ou uma parte (`exemplo.com/jogo`). Travado, dá para adicionar, mas não para tirar.

## Meia hora por dia

Travado, aparece o botão **Usar a meia hora de hoje**. Ele abre tudo por 30 minutos seguidos, uma vez por dia, e não dá para pausar. No fim, o que estiver aberto fecha.

- O dia vira à meia-noite.
- Durante a folga continua não dando para desmarcar app nem tirar site.
- Cada aparelho tem a sua: usar a do celular não gasta a do PC.
- A duração é `DURA`, em `Folga.java`.

## Arquivos

| Arquivo | O que faz |
|---|---|
| `Vigia.java` | o serviço: percebe o app ou site e expulsa |
| `Placar.java` | lê o Firebase e guarda o último estado |
| `Pessoa.java`, `Regra.java` | a mesma conta do site e do PC |
| `Folga.java` | a meia hora por dia |
| `Apps.java` | os apps instalados e quais travam |
| `Sites.java` | os sites que a pessoa adicionou |
| `Endereco.java` | entende um endereço e diz se ele trava |
| `Parecidos.java` | que apps travam, pelo nome do pacote |
| `Tela.java` | a tela do app; o desenho está em `res/layout` |

## Limites

- O endereço é lido na barra do navegador. Funciona no Fennec, Firefox e IronFox e no Chrome, Brave, Edge e Vivaldi. Se uma atualização mudar a barra, o bloqueio de sites para e o de apps continua. Os nomes estão no começo de `Vigia.java`.
- App instalado depois só é notado quando o Corrida é aberto de novo.
- Enquanto um balão de dica do navegador cobre a tela, o endereço não é visto. A trava age quando ele fecha.
- Outros navegadores não são vistos. Dá para marcar o navegador inteiro na lista de apps.
- Dá para desligar o serviço nas configurações. A trava atrapalha o impulso, não é um cofre.
