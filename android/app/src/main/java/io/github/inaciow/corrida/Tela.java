package io.github.inaciow.corrida;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONException;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

public class Tela extends Activity {
    private static final Locale BR = Locale.forLanguageTag("pt-BR");

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final Set<String> abertos = new HashSet<>();
    private Placar placar;
    private Apps apps;
    private Sites sites;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        placar = new Placar(this);
        apps = new Apps(this, placar.prefs());
        sites = new Sites(placar.prefs());
        setContentView(R.layout.tela);
        avisa(0);
        toque(R.id.site, () -> abre(new Intent(Intent.ACTION_VIEW, Uri.parse(Placar.SITE))));
        toque(R.id.colar, this::cola);
        toque(R.id.folga, this::pedeFolga);
        toque(R.id.acessibilidade, () -> abre(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        toque(R.id.info, () -> abre(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", getPackageName(), null))));
        toque(R.id.conferir, this::confere);
        toque(R.id.mandar, this::manda);
        toque(R.id.por, this::poeSite);
        ((EditText) findViewById(R.id.endereco)).setOnEditorActionListener((v, acao, tecla) -> {
            poeSite();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        Vigia.escolheDeNovo();
        pinta();
        pintaSites();
        pintaApps();
        if (placar.configurado()) confere();
    }

    @Override
    protected void onDestroy() {
        fila.shutdown();
        super.onDestroy();
    }

    private void pinta() {
        Regra regra = placar.regra();
        boolean pronto = placar.configurado();
        boolean travado = placar.travado();
        boolean folga = travado && placar.folga() > 0;

        TextView situacao = findViewById(R.id.situacao);
        situacao.setText(!pronto || regra == null ? R.string.nome : folga ? R.string.na_folga : travado ? R.string.travado : R.string.liberado);
        situacao.setTextColor(getColor(regra == null ? R.color.texto : travado && !folga ? R.color.alerta : R.color.cor));

        mostra(R.id.saldo, regra != null);
        mostra(R.id.meta, regra != null);
        if (regra != null) {
            int n = Regra.paginas(placar.falta());
            escreve(R.id.saldo, getResources().getQuantityString(travado ? R.plurals.para_liberar : R.plurals.de_sobra, n == 0 ? 2 : n, n));
            escreve(R.id.meta, getString(R.string.meta, (int) Math.ceil(regra.meta() - 1e-6),
                NumberFormat.getInstance(BR).format(regra.fator()), regra.contra().nome()));
        }

        pintaFolga(travado && ligado());
        mostra(R.id.configurar, !pronto);
        mostra(R.id.ligar, pronto && !ligado());
        pintaGente();
    }

    private void pintaFolga(boolean preso) {
        long resta = placar.folga();
        mostra(R.id.folga, preso && resta == 0 && !placar.folgaUsada());
        mostra(R.id.folga_como, preso);
        escreve(R.id.folga_como, resta > 0
            ? getString(R.string.folga_ate, DateFormat.getTimeInstance(DateFormat.SHORT, BR).format(new Date(System.currentTimeMillis() + resta)))
            : getString(placar.folgaUsada() ? R.string.folga_usada : R.string.folga_como));
    }

    private void pedeFolga() {
        new AlertDialog.Builder(this)
            .setTitle(R.string.folga_pergunta)
            .setMessage(R.string.folga_como)
            .setNegativeButton(R.string.agora_nao, null)
            .setPositiveButton(R.string.comecar, (d, qual) -> {
                placar.usaFolga();
                pinta();
            })
            .show();
    }

    private void pintaGente() {
        List<Pessoa> gente = placar.gente();
        ViewGroup lista = findViewById(R.id.gente);
        lista.removeAllViews();
        mostra(R.id.placar, placar.configurado());
        double topo = gente.isEmpty() ? 0 : gente.get(0).total();
        for (Pessoa p : gente) {
            View v = getLayoutInflater().inflate(R.layout.pessoa, lista, false);
            escreve(v, R.id.nome, p.nome());
            escreve(v, R.id.paginas, plural(R.plurals.paginas, p.total()));
            ((ProgressBar) v.findViewById(R.id.barra)).setProgress(topo > 0 ? (int) (1000 * p.total() / topo) : 0);
            ViewGroup livros = v.findViewById(R.id.livros);
            for (Pessoa.Livro l : p.livros()) pintaLivro(livros, l);
            if (p.livros().isEmpty()) escreve(novoLivro(livros), R.id.titulo, getString(R.string.sem_livros));
            arruma(v, p);
            v.setOnClickListener(x -> {
                if (!abertos.remove(p.id())) abertos.add(p.id());
                arruma(v, p);
            });
            lista.addView(v);
        }
    }

    private void arruma(View v, Pessoa p) {
        boolean aberto = abertos.contains(p.id());
        String fim = plural(R.plurals.terminados, p.terminados());
        escreve(v, R.id.detalhe, aberto ? fim : getString(R.string.ver_livros, fim));
        v.findViewById(R.id.livros).setVisibility(aberto ? View.VISIBLE : View.GONE);
    }

    private void pintaLivro(ViewGroup livros, Pessoa.Livro l) {
        View v = novoLivro(livros);
        String quanto = l.ate() >= 1 ? getString(R.string.terminado) : NumberFormat.getPercentInstance(BR).format(l.ate());
        escreve(v, R.id.titulo, l.titulo());
        escreve(v, R.id.lugar, l.paginas() > 0
            ? getString(R.string.livro, quanto, Math.round(l.lidas()), Math.round(l.paginas()))
            : getString(R.string.livro_sem_total, quanto));
    }

    private View novoLivro(ViewGroup livros) {
        View v = getLayoutInflater().inflate(R.layout.livro, livros, false);
        livros.addView(v);
        return v;
    }

    private void pintaSites() {
        ViewGroup lista = findViewById(R.id.sites);
        lista.removeAllViews();
        boolean preso = placar.travado() && ligado();
        for (String site : sites.meus()) {
            View v = getLayoutInflater().inflate(R.layout.site, lista, false);
            escreve(v, R.id.nome, site);
            Button tira = v.findViewById(R.id.tirar);
            tira.setContentDescription(getString(R.string.tirar_site, site));
            tira.setVisibility(preso ? View.GONE : View.VISIBLE);
            tira.setOnClickListener(x -> {
                sites.tira(site);
                pintaSites();
            });
            lista.addView(v);
        }
    }

    private void poeSite() {
        EditText campo = findViewById(R.id.endereco);
        if (sites.poe(campo.getText().toString())) {
            campo.setText("");
            pintaSites();
        } else {
            campo.setError(getString(R.string.site_errado));
        }
    }

    private void pintaApps() {
        fila.execute(() -> {
            List<Apps.App> todos = apps.todos();
            List<Drawable> icones = todos.stream().map(a -> a.info().loadIcon(getPackageManager())).collect(Collectors.toList());
            runOnUiThread(() -> {
                ViewGroup lista = findViewById(R.id.apps);
                lista.removeAllViews();
                boolean preso = placar.travado() && ligado();
                for (int i = 0; i < todos.size(); i++) pintaApp(lista, todos.get(i), icones.get(i), preso);
            });
        });
    }

    private void pintaApp(ViewGroup lista, Apps.App a, Drawable icone, boolean preso) {
        View v = getLayoutInflater().inflate(R.layout.app, lista, false);
        boolean sempre = Parecidos.sempre(a.pacote());
        ((ImageView) v.findViewById(R.id.icone)).setImageDrawable(icone);
        escreve(v, R.id.nome, a.nome());
        escreve(v, R.id.pacote, sempre ? getString(R.string.sempre) : a.pacote());
        Switch chave = v.findViewById(R.id.chave);
        chave.setContentDescription(a.nome());
        chave.setChecked(a.marcado());
        chave.setEnabled(!sempre && !(a.marcado() && preso));
        chave.setOnCheckedChangeListener((x, sim) -> {
            apps.marca(a.pacote(), sim);
            if (sim && placar.travado() && ligado()) chave.setEnabled(false);
        });
        lista.addView(v);
    }

    private boolean ligado() {
        String todos = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        ComponentName eu = new ComponentName(this, Vigia.class);
        return todos != null && (todos.contains(eu.flattenToString()) || todos.contains(eu.flattenToShortString()));
    }

    private void cola() {
        ClipData copia = getSystemService(ClipboardManager.class).getPrimaryClip();
        try {
            if (copia == null) throw new JSONException("vazio");
            placar.configura(copia.getItemAt(0).coerceToText(this).toString());
            pinta();
            confere();
        } catch (JSONException e) {
            avisa(R.string.copia_antes);
        }
    }

    private void confere() {
        avisa(R.string.conferindo);
        fila.execute(() -> {
            int erro = 0;
            try {
                placar.atualiza();
            } catch (Placar.SemRegra e) {
                erro = R.string.sem_regra;
            } catch (Exception e) {
                erro = R.string.sem_resposta;
            }
            int aviso = erro;
            runOnUiThread(() -> {
                avisa(aviso);
                pinta();
                pintaSites();
                pintaApps();
            });
        });
    }

    private void manda() {
        fila.execute(() -> {
            StringBuilder lista = new StringBuilder();
            for (Apps.App a : apps.todos()) {
                lista.append(a.marcado() ? "[x] " : "[ ] ").append(a.nome()).append(" | ").append(a.pacote()).append('\n');
            }
            Intent envia = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, lista.toString());
            runOnUiThread(() -> abre(Intent.createChooser(envia, null)));
        });
    }

    private void abre(Intent i) {
        startActivity(i);
    }

    private void avisa(int texto) {
        mostra(R.id.aviso, texto != 0);
        if (texto != 0) escreve(R.id.aviso, getString(texto));
    }

    private String plural(int id, double n) {
        int inteiro = (int) Math.round(n);
        return getResources().getQuantityString(id, inteiro == 0 ? 2 : inteiro, inteiro);
    }

    private void toque(int id, Runnable acao) {
        findViewById(id).setOnClickListener(v -> acao.run());
    }

    private void mostra(int id, boolean sim) {
        findViewById(id).setVisibility(sim ? View.VISIBLE : View.GONE);
    }

    private void escreve(int id, String texto) {
        ((TextView) findViewById(id)).setText(texto);
    }

    private static void escreve(View v, int id, String texto) {
        ((TextView) v.findViewById(id)).setText(texto);
    }
}
