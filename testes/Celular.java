package io.github.inaciow.corrida;

import java.util.Arrays;

public class Celular {
    public static void main(String[] a) {
        if (a[0].equals("site")) {
            for (int i = 1; i < a.length; i++) System.out.println(Sites.algum(a[i]));
        } else if (a[0].equals("app")) {
            for (int i = 1; i < a.length; i++) System.out.println(Parecidos.trava(a[i]));
        } else {
            double falta = Conta.falta(Double.parseDouble(a[0]), livros(a[1]), livros(a[2]));
            System.out.println(falta + " " + Conta.trava(falta));
        }
    }

    static double[] livros(String t) {
        if (t.isEmpty()) return new double[0];
        return Arrays.stream(t.split(",")).mapToDouble(Double::parseDouble).toArray();
    }
}
