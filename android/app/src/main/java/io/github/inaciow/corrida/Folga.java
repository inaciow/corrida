package io.github.inaciow.corrida;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

final class Folga {
    static final String CHAVE = "folga";
    static final long DURA = 30 * 60_000;

    static long resta(long inicio, long agora) {
        long passou = agora - inicio;
        return passou >= 0 && passou < DURA ? DURA - passou : 0;
    }

    static boolean usada(long inicio, long agora, ZoneId fuso) {
        return dia(inicio, fuso).equals(dia(agora, fuso));
    }

    private static LocalDate dia(long quando, ZoneId fuso) {
        return Instant.ofEpochMilli(quando).atZone(fuso).toLocalDate();
    }
}
