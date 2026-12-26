package io.github.inaciow.corrida;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

final class Placar {
    static final String SITE = "https://inaciow.github.io/corrida/";
    static final Set<String> PADRAO = Set.of(
        "com.twitter.android",
        "com.google.android.youtube",
        "com.instagram.android",
        "com.pinterest"
    );

    private static final String LOGIN =
        "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";
    private static final String BANCO =
        "https://firestore.googleapis.com/v1/projects/%s/databases/(default)/documents/";

    private final SharedPreferences p;

    Placar(Context c) {
        p = c.getSharedPreferences("corrida", Context.MODE_PRIVATE);
    }

    SharedPreferences prefs() {
        return p;
    }

    Set<String> apps() {
        return p.getStringSet("apps", PADRAO);
    }

    void apps(Set<String> novos) {
        p.edit().putStringSet("apps", novos).apply();
    }

    void configura(String texto) throws JSONException {
        JSONObject c = new JSONObject(texto);
        for (String campo : new String[] {"chave", "projeto", "email", "senha"}) c.getString(campo);
        p.edit().putString("cfg", c.toString()).putLong("quando", 0).apply();
    }

    boolean configurado() {
        return p.contains("cfg");
    }

    boolean travado() {
        return Conta.trava(falta());
    }

    double falta() {
        return Double.longBitsToDouble(p.getLong("falta", 0));
    }

    long idade() {
        return Math.abs(System.currentTimeMillis() - p.getLong("quando", 0));
    }

    void atualiza() throws IOException, JSONException {
        JSONObject c = new JSONObject(p.getString("cfg", "{}"));
        String token = pede(LOGIN + c.getString("chave"), null, new JSONObject()
            .put("email", c.getString("email"))
            .put("password", c.getString("senha"))
            .put("returnSecureToken", true)).getString("idToken");

        String banco = String.format(BANCO, c.getString("projeto"));
        JSONObject regra = pede(banco + "regra/atual", token, null).getJSONObject("fields");
        double falta = Conta.falta(
            numero(regra, "fator"),
            livros(banco, token, regra.getJSONObject("quem").getString("stringValue")),
            livros(banco, token, regra.getJSONObject("contra").getString("stringValue")));

        p.edit()
            .putLong("falta", Double.doubleToLongBits(falta))
            .putLong("quando", System.currentTimeMillis())
            .apply();
    }

    private static double[][] livros(String banco, String token, String id) throws IOException, JSONException {
        JSONObject todos = pede(banco + "gente/" + id, token, null)
            .getJSONObject("fields").getJSONObject("livros").getJSONObject("mapValue").optJSONObject("fields");
        List<double[]> lista = new ArrayList<>();
        if (todos != null) {
            for (Iterator<String> i = todos.keys(); i.hasNext(); ) {
                JSONObject l = todos.getJSONObject(i.next()).getJSONObject("mapValue").getJSONObject("fields");
                lista.add(new double[] {numero(l, "de"), numero(l, "ate")});
            }
        }
        return lista.toArray(new double[0][]);
    }

    private static double numero(JSONObject campos, String nome) {
        JSONObject v = campos.optJSONObject(nome);
        return v == null ? 0 : v.optDouble("doubleValue", v.optDouble("integerValue", 0));
    }

    private static JSONObject pede(String url, String token, JSONObject corpo) throws IOException, JSONException {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        try {
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);
            if (token != null) con.setRequestProperty("Authorization", "Bearer " + token);
            if (corpo != null) {
                con.setDoOutput(true);
                con.setRequestProperty("Content-Type", "application/json");
                con.getOutputStream().write(corpo.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (con.getResponseCode() != 200) throw new IOException("resposta " + con.getResponseCode());
            try (InputStream in = con.getInputStream()) {
                ByteArrayOutputStream tudo = new ByteArrayOutputStream();
                byte[] parte = new byte[8192];
                for (int n; (n = in.read(parte)) > 0; ) tudo.write(parte, 0, n);
                return new JSONObject(tudo.toString("UTF-8"));
            }
        } finally {
            con.disconnect();
        }
    }
}
