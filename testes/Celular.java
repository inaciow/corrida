package io.github.inaciow.corrida;

import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public class Celular {
    public static void main(String[] a) {
        if (a[0].equals("site")) {
            for (int i = 1; i < a.length; i++) System.out.println(Endereco.trava(a[i], List.of("krillion.exemplo", "jogos.com/xadrez", "github.io")));
        } else if (a[0].equals("app") || a[0].equals("categoria")) {
            for (int i = 1; i < a.length; i++) System.out.println(Parecidos.distrai(a[i], a[0].equals("categoria")));
        } else if (a[0].equals("folga")) {
            long inicio = Instant.parse(a[1]).toEpochMilli();
            long agora = Instant.parse(a[2]).toEpochMilli();
            System.out.println(Folga.resta(inicio, agora) / 1000 + " " + Folga.usada(inicio, agora, ZoneId.of("America/Sao_Paulo")));
        } else {
            double falta = new Regra(pessoa(a[1]), pessoa(a[2]), Double.parseDouble(a[0])).falta();
            System.out.println(falta + " " + Regra.trava(falta));
        }
    }

    static Pessoa pessoa(String t) {
        return new Pessoa("", "", Arrays.stream(t.split(",")).filter(l -> !l.isEmpty()).map(l -> l.split(":"))
            .map(l -> new Pessoa.Livro("", Double.parseDouble(l[0]), Double.parseDouble(l[1]))).toList());
    }
}
