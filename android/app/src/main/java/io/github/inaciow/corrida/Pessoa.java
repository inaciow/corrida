package io.github.inaciow.corrida;

import java.util.List;

record Pessoa(String id, String nome, List<Livro> livros) {
    record Livro(String titulo, double ate, double paginas) {
        double lidas() {
            return ate * paginas;
        }
    }

    double total() {
        return livros.stream().mapToDouble(Livro::lidas).sum();
    }

    int terminados() {
        return (int) livros.stream().filter(l -> l.ate >= 1).count();
    }
}
