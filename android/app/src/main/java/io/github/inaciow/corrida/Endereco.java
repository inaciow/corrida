package io.github.inaciow.corrida;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Endereco {
    private static final String PLACAR = "inaciow.github.io";
    private static final List<String> SEMPRE = List.of(
        "twitter.com", "x.com",
        "youtube.com", "youtu.be", "youtube-nocookie.com",
        "instagram.com",
        "pinterest.com", "tiktok.com", "reddit.com", "facebook.com", "threads.net", "threads.com", "twitch.tv", "kwai.com", "tumblr.com", "bsky.app", "9gag.com", "pinterest.com.br", "pin.it"
    );
    private static final Pattern FORMA = Pattern.compile(
        "(?:[a-z]+://)?(?:www\\.)?([\\p{L}\\d-]+(?:\\.[\\p{L}\\d-]+)+)(?::\\d+)?(/[^?#]*)?(?:[?#].*)?");

    static String limpa(String texto) {
        if (texto == null) return null;
        Matcher m = FORMA.matcher(texto.trim().toLowerCase(Locale.ROOT).replaceFirst("[.,]+$", ""));
        if (!m.matches()) return null;
        return m.group(1) + (m.group(2) == null ? "" : m.group(2).replaceFirst("/+$", ""));
    }

    static boolean trava(String texto, Collection<String> meus) {
        if (texto == null) return false;
        for (String parte : texto.trim().split("\\s+")) {
            String e = limpa(parte);
            if (e != null && !placar(e) && (dentro(e, SEMPRE) || dentro(e, meus))) return true;
        }
        return false;
    }

    static boolean placar(String endereco) {
        return dentro(endereco, List.of(PLACAR));
    }

    private static boolean dentro(String endereco, Collection<String> sites) {
        for (String site : sites) {
            int barra = site.indexOf('/');
            String host = barra < 0 ? site : site.substring(0, barra);
            String caminho = barra < 0 ? "" : site.substring(barra);
            String outro = endereco.replaceFirst("/.*$", "");
            String resto = endereco.substring(outro.length());
            if (!outro.equals(host) && !outro.endsWith("." + host)) continue;
            if (caminho.isEmpty() || resto.equals(caminho) || resto.startsWith(caminho + "/")) return true;
        }
        return false;
    }
}
