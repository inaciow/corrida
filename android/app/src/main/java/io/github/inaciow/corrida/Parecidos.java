package io.github.inaciow.corrida;

import java.util.regex.Pattern;

final class Parecidos {
    private static final Pattern SEMPRE = Pattern.compile("youtube|twitter|instagram|pinterest");
    private static final Pattern DISTRAI = Pattern.compile(
        "tiktok|musically|ugc\\.trill|reddit|facebook\\.(katana|lite)|barcelona|twitch|kwai|tumblr|bsky|bluesky|ninegag"
        + "|netflix|disney|primevideo|\\.avod|\\.hbo|globoplay|crunchyroll|discord"
        + "|shopee|aliexpress|\\.shein|zzkko|\\.temu|mercadolibre|steam|roblox|supercell");
    private static final Pattern NUNCA = Pattern.compile(
        "music(?!ally)|snapchat|whatsapp|telegram|signal|messag|messenger|\\.orca|linkedin|spotify|koreader|dialer|contacts|camera");

    static boolean sempre(String pacote) {
        return SEMPRE.matcher(pacote).find() && !nunca(pacote);
    }

    static boolean distrai(String pacote, boolean categoria) {
        return !nunca(pacote) && (categoria || SEMPRE.matcher(pacote).find() || DISTRAI.matcher(pacote).find());
    }

    private static boolean nunca(String pacote) {
        return NUNCA.matcher(pacote).find();
    }
}
