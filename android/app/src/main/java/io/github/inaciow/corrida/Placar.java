package io.github.inaciow.corrida;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

final class Placar {
    static final String SITE = "https://inaciow.github.io/corrida/";

    private static final String LOGIN =
        "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";
    private static final String BANCO =
        "https://firestore.googleapis.com/v1/projects/%s/databases/(default)/documents/";

    static final class SemRegra extends IOException {
    }

    private final SharedPreferences p;

    Placar(Context c) {
        p = c.getSharedPreferences("corrida", Context.MODE_PRIVATE);
    }

    SharedPreferences prefs() {
        return p;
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
        return Regra.trava(falta());
    }

    boolean fecha() {
        return travado() && folga() == 0;
    }

    long folga() {
        return Folga.resta(p.getLong(Folga.CHAVE, 0), System.currentTimeMillis());
    }

    boolean folgaUsada() {
        return Folga.usada(p.getLong(Folga.CHAVE, 0), System.currentTimeMillis(), ZoneId.systemDefault());
    }

    void usaFolga() {
        p.edit().putLong(Folga.CHAVE, System.currentTimeMillis()).apply();
    }

    double falta() {
        return Double.longBitsToDouble(p.getLong("falta", 0));
    }

    long idade() {
        return Math.abs(System.currentTimeMillis() - p.getLong("quando", 0));
    }

    List<Pessoa> gente() {
        try {
            return pessoas(new JSONArray(p.getString("gente", "[]")));
        } catch (JSONException e) {
            return List.of();
        }
    }

    Regra regra() {
        try {
            return regra(new JSONObject(p.getString("regra", "{}")), gente());
        } catch (JSONException e) {
            return null;
        }
    }

    void atualiza() throws IOException, JSONException {
        JSONObject c = new JSONObject(p.getString("cfg", "{}"));
        String token = pede(LOGIN + c.getString("chave"), null, new JSONObject()
            .put("email", c.getString("email"))
            .put("password", c.getString("senha"))
            .put("returnSecureToken", true)).getString("idToken");

        String banco = String.format(BANCO, c.getString("projeto"));
        JSONArray docs = pede(banco + "gente?pageSize=100", token, null).getJSONArray("documents");
        p.edit().putString("gente", docs.toString()).apply();

        JSONObject regra = pede(banco + "regra/atual", token, null);
        Regra r = regra(regra, pessoas(docs));
        p.edit()
            .putString("regra", regra.toString())
            .putLong("falta", Double.doubleToLongBits(r.falta()))
            .putLong("quando", System.currentTimeMillis())
            .apply();
    }

    private static Regra regra(JSONObject doc, List<Pessoa> gente) throws JSONException {
        JSONObject c = doc.getJSONObject("fields");
        return new Regra(acha(gente, c, "quem"), acha(gente, c, "contra"), numero(c, "fator"));
    }

    private static Pessoa acha(List<Pessoa> gente, JSONObject c, String campo) throws JSONException {
        String id = texto(c, campo);
        for (Pessoa p : gente) if (p.id().equals(id)) return p;
        throw new JSONException("falta " + campo);
    }

    private static List<Pessoa> pessoas(JSONArray docs) throws JSONException {
        List<Pessoa> gente = new ArrayList<>();
        for (int i = 0; i < docs.length(); i++) {
            JSONObject doc = docs.getJSONObject(i);
            JSONObject c = doc.getJSONObject("fields");
            String caminho = doc.getString("name");
            gente.add(new Pessoa(caminho.substring(caminho.lastIndexOf('/') + 1), texto(c, "nome"), livros(c)));
        }
        gente.sort(Comparator.comparingDouble(Pessoa::total).reversed());
        return gente;
    }

    private static List<Pessoa.Livro> livros(JSONObject pessoa) throws JSONException {
        List<Pessoa.Livro> lista = new ArrayList<>();
        JSONObject todos = pessoa.getJSONObject("livros").getJSONObject("mapValue").optJSONObject("fields");
        if (todos == null) return lista;
        for (Iterator<String> i = todos.keys(); i.hasNext(); ) {
            JSONObject l = todos.getJSONObject(i.next()).getJSONObject("mapValue").getJSONObject("fields");
            lista.add(new Pessoa.Livro(texto(l, "titulo"), numero(l, "ate"), numero(l, "paginas")));
        }
        lista.sort(Comparator.comparing((Pessoa.Livro l) -> l.ate() >= 1)
            .thenComparing(Comparator.comparingDouble(Pessoa.Livro::ate).reversed()));
        return lista;
    }

    private static String texto(JSONObject campos, String nome) {
        JSONObject v = campos.optJSONObject(nome);
        return v == null ? "" : v.optString("stringValue");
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
            int cod = con.getResponseCode();
            if (cod == 404) throw new SemRegra();
            if (cod != 200) throw new IOException("resposta " + cod);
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
