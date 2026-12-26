package io.github.inaciow.corrida;

import java.util.List;
import java.util.Locale;

final class Sites {
    private static final List<String> LISTA = List.of(
        "twitter.com", "x.com",
        "youtube.com", "youtu.be", "youtube-nocookie.com",
        "instagram.com",
        "pinterest.com", "tiktok.com", "reddit.com", "facebook.com", "threads.net", "threads.com", "twitch.tv", "kwai.com", "tumblr.com", "bsky.app", "9gag.com", "pinterest.com.br", "pin.it"
    );

    static boolean algum(String texto) {
        if (texto == null) return false;
        for (String parte : texto.trim().split("\\s+")) {
            if (proibido(parte.replaceFirst("[.,]+$", ""))) return true;
        }
        return false;
    }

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
