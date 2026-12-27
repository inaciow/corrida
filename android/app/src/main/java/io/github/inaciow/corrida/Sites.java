package io.github.inaciow.corrida;

import android.content.SharedPreferences;

import java.util.Set;
import java.util.TreeSet;

final class Sites {
    static final String CHAVE = "sites";

    private final SharedPreferences p;

    Sites(SharedPreferences p) {
        this.p = p;
    }

    Set<String> meus() {
        return new TreeSet<>(p.getStringSet(CHAVE, Set.of()));
    }

    boolean poe(String texto) {
        String site = Endereco.limpa(texto);
        if (site == null || Endereco.placar(site)) return false;
        Set<String> lista = meus();
        lista.add(site);
        p.edit().putStringSet(CHAVE, lista).apply();
        return true;
    }

    void tira(String site) {
        Set<String> lista = meus();
        lista.remove(site);
        p.edit().putStringSet(CHAVE, lista).apply();
    }
}
