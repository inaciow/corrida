package io.github.inaciow.corrida;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONException;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class Tela extends Activity {
    private Placar placar;
    private LinearLayout corpo;
    private String aviso = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        placar = new Placar(this);
        int margem = Math.round(20 * getResources().getDisplayMetrics().density);
        corpo = new LinearLayout(this);
        corpo.setOrientation(LinearLayout.VERTICAL);
        corpo.setPadding(margem, margem, margem, margem);
        ScrollView rolo = new ScrollView(this);
        rolo.setFitsSystemWindows(true);
        rolo.addView(corpo);
        setContentView(rolo);
    }

    @Override
    protected void onResume() {
        super.onResume();
        pinta();
        if (placar.configurado()) confere();
    }

    private void pinta() {
        corpo.removeAllViews();
        texto(situacao(), 24);
        if (!aviso.isEmpty()) texto(aviso, 14);
        botao("Colar configuração", this::cola);
        botao("Ligar o serviço", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (placar.configurado()) botao("Conferir agora", this::confere);
        texto("Apps que travam", 18);
        lista();
    }

    private String situacao() {
        if (!placar.configurado()) return "Falta configurar";
        double falta = placar.falta();
        return placar.travado()
            ? String.format("Travado: faltam %.1f%% de um livro", falta * 100)
            : String.format("Liberado: sobram %.1f%% de um livro", -falta * 100);
    }

    private void lista() {
        PackageManager pm = getPackageManager();
        Map<String, String> nomes = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Intent abre = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(abre, 0)) {
            String pacote = r.activityInfo.packageName;
            if (!pacote.equals(getPackageName())) nomes.put(r.loadLabel(pm) + "\n" + pacote, pacote);
        }
        nomes.forEach((nome, pacote) -> {
            CheckBox c = new CheckBox(this);
            c.setText(nome);
            c.setChecked(placar.apps().contains(pacote));
            c.setEnabled(!(c.isChecked() && placar.travado()));
            c.setOnCheckedChangeListener((v, marcado) -> {
                Set<String> novos = new HashSet<>(placar.apps());
                if (marcado) novos.add(pacote);
                else novos.remove(pacote);
                placar.apps(novos);
            });
            corpo.addView(c);
        });
    }

    private void cola() {
        ClipData copia = getSystemService(ClipboardManager.class).getPrimaryClip();
        try {
            if (copia == null) throw new JSONException("vazio");
            placar.configura(copia.getItemAt(0).coerceToText(this).toString());
            aviso = "Configurado.";
            confere();
        } catch (JSONException e) {
            aviso = "Copia a configuração no site, em Aparelhos > Ligar celular, e tenta de novo.";
        }
        pinta();
    }

    private void confere() {
        new Thread(() -> {
            String resultado = "";
            try {
                placar.atualiza();
            } catch (Exception e) {
                resultado = String.valueOf(e.getMessage()).equals("resposta 404")
                    ? "Falta escolher a regra no site."
                    : "Sem resposta do placar: " + e.getMessage();
            }
            String novo = resultado;
            runOnUiThread(() -> {
                aviso = novo;
                pinta();
            });
        }).start();
    }

    private void texto(String t, int tamanho) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(tamanho);
        v.setPadding(0, 16, 0, 16);
        corpo.addView(v);
    }

    private void botao(String t, Runnable acao) {
        Button v = new Button(this);
        v.setText(t);
        v.setOnClickListener(x -> acao.run());
        corpo.addView(v);
    }
}
