package io.github.inaciow.corrida;

import java.util.List;
import java.util.Locale;

final class Sites {
    private static final List<String> LISTA = List.of(
        "twitter.com", "x.com",
        "youtube.com", "youtu.be", "youtube-nocookie.com",
        "instagram.com",
        "pinterest.com", "pinterest.com.br", "pin.it"
    );

    static boolean proibido(String endereco) {
        if (endereco == null) return false;
        String host = endereco.trim().toLowerCase(Locale.ROOT)
            .replaceFirst("^[a-z]+://", "")
            .replaceFirst("[/?#:\\s].*$", "");
        for (String site : LISTA) {
            if (host.equals(site) || host.endsWith("." + site)) return true;
        }
        return false;
    }
}
