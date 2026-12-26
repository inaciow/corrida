package io.github.inaciow.corrida;

record Regra(Pessoa quem, Pessoa contra, double fator) {
    double meta() {
        return fator * contra.total();
    }

    double falta() {
        return meta() - quem.total();
    }

    static boolean trava(double falta) {
        return falta > 1e-6;
    }

    static int paginas(double falta) {
        return (int) (trava(falta) ? Math.ceil(falta - 1e-6) : Math.floor(1e-6 - falta));
    }
}
