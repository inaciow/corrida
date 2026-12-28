# Kindle

`corrida.koplugin` é um plugin do KOReader. Ele anota a porcentagem do livro aberto e manda para o placar:

- ao fechar o livro, ao dormir e antes de desligar o Wi-Fi, se o Wi-Fi estiver ligado;
- quando o Wi-Fi conecta;
- pelo menu, em **Corrida: mandar agora**. Só essa opção liga o Wi-Fi sozinha.

Sem Wi-Fi, a leitura fica anotada e vai na próxima conexão. Assim o plugin não gasta bateria ligando o Wi-Fi.

## Instalar

1. Confere o estado do Kindle e faz backup de `koreader/settings/` e `koreader/plugins/`.
2. Fecha o KOReader.
3. Copia a pasta `corrida.koplugin` para `/mnt/us/koreader/plugins/`.
4. No site, abre **Aparelhos** > **Ligar Kindle** e copia o `corrida.lua` baixado para `/mnt/us/koreader/settings/`.
5. Abre o KOReader, abre um livro e usa **Corrida: mandar agora**.

O mesmo plugin serve no KOReader do Android. Com o mesmo arquivo EPUB, os dois aparelhos contam como um livro só.

## Bom saber

- O total de páginas não depende da fonte nem do tamanho da tela. Se o EPUB traz a lista de páginas da edição impressa, vale ela. Se não traz, ou se a lista não bate com o tamanho do texto, cada 1.500 letras contam como uma página, o mesmo padrão do KOReader. Em livro só de imagens, cada tela é uma página.
- O total calculado pode ficar um pouco longe do livro físico, porque cada edição tem um tamanho. O que for posto no site vale mais: o Kindle só manda o total de livro que ainda não tem, uma vez.
- Vale a última posição. Voltar páginas diminui o total, e reabrir do começo um livro terminado faz ele deixar de contar.
- Muito livro acaba antes de 100%, por causa das páginas finais. Nesse caso, usa **Terminei** no site.
- Não adiciona no site um livro que vem do Kindle, senão ele conta duas vezes.

## Desfazer

Apaga `plugins/corrida.koplugin`, `settings/corrida.lua` e `settings/corrida_fila.lua`.

Se algo falhar, procura `Corrida:` no `crash.log` do KOReader.
