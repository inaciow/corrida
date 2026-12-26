package io.github.inaciow.corrida;

final class Conta {
    static double total(double[][] livros) {
        double soma = 0;
        for (double[] l : livros) soma += Math.max(0, l[1] - l[0]);
        return soma;
    }

    static double falta(double fator, double[][] quem, double[][] contra) {
        return fator * total(contra) - total(quem);
    }

    static boolean trava(double falta) {
        return falta > 1e-9;
    }
}
