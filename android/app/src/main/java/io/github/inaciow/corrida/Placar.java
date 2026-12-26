package io.github.inaciow.corrida;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class Placar {
    static final String SITE = "https://inaciow.github.io/corrida/";

    private static final String LOGIN =
        "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=";
    private static final String BANCO =
        "https://firestore.googleapis.com/v1/projects/%s/databases/(default)/documents/";

    private final Context c;
    private final SharedPreferences p;

    Placar(Context c) {
        this.c = c;
        p = c.getSharedPreferences("corrida", Context.MODE_PRIVATE);
    }

    SharedPreferences prefs() {
        return p;
    }

    Set<String> apps() {
        Set<String> todos = new HashSet<>(p.getStringSet("apps", Set.of()));
        for (String pacote : instalados().values()) {
            if (Parecidos.trava(pacote)) todos.add(pacote);
        }
        return todos;
    }

    Map<String, String> instalados() {
        PackageManager pm = c.getPackageManager();
        Map<String, String> nomes = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Intent abre = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(abre, 0)) {
            String pacote = r.activityInfo.packageName;
            if (!pacote.equals(c.getPackageName())) nomes.put(r.loadLabel(pm) + "\n" + pacote, pacote);
        }
        return nomes;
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

    private static double[] livros(String banco, String token, String id) throws IOException, JSONException {
        JSONObject todos = pede(banco + "gente/" + id, token, null)
            .getJSONObject("fields").getJSONObject("livros").getJSONObject("mapValue").optJSONObject("fields");
        if (todos == null) return new double[0];
        double[] lista = new double[todos.length()];
        int n = 0;
        for (Iterator<String> i = todos.keys(); i.hasNext(); ) {
            JSONObject l = todos.getJSONObject(i.next()).getJSONObject("mapValue").getJSONObject("fields");
            lista[n++] = numero(l, "ate");
        }
        return lista;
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
