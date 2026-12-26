package io.github.inaciow.corrida;

import java.util.regex.Pattern;

final class Parecidos {
    private static final Pattern SEMPRE = Pattern.compile("youtube|twitter|instagram|pinterest");
    private static final Pattern NUNCA = Pattern.compile("music");

    static boolean trava(String pacote) {
        return SEMPRE.matcher(pacote).find() && !NUNCA.matcher(pacote).find();
    }
}
