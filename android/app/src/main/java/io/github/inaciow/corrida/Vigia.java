package io.github.inaciow.corrida;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Vigia extends AccessibilityService {
    private static final Set<String> CHROMES = Set.of(
        "com.android.chrome", "com.brave.browser", "com.microsoft.emmx", "com.vivaldi.browser");
    private static final Set<String> FIREFOXES = Set.of(
        "org.mozilla.fennec_fdroid", "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.fenix",
        "org.ironfoxoss.ironfox");
    private static final String BARRA_FIREFOX = "ADDRESSBAR_URL_BOX";
    private static final String BARRA_ANTIGA = ":id/mozac_browser_toolbar_url_view";
    private static final long VALIDADE = 60_000;
    private static final long VALIDADE_TRAVADO = 3_000;
    private static final long PAUSA = 2_000;

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final Handler tela = new Handler(Looper.getMainLooper());
    private final SharedPreferences.OnSharedPreferenceChangeListener mudou = (p, chave) -> {
        if ("apps".equals(chave)) escolhe();
    };
    private static Vigia ativo;
    private Placar placar;
    private Set<String> apps = Set.of();
    private boolean buscando;
    private long ultimo;

    @Override
    protected void onServiceConnected() {
        placar = new Placar(this);
        ativo = this;
        placar.prefs().registerOnSharedPreferenceChangeListener(mudou);
        escolhe();
    }

    static void escolheDeNovo() {
        if (ativo != null) ativo.escolhe();
    }

    private void escolhe() {
        apps = placar.apps();
        Set<String> todos = new TreeSet<>(apps);
        todos.addAll(CHROMES);
        todos.addAll(FIREFOXES);
        AccessibilityServiceInfo info = getServiceInfo();
        info.packageNames = todos.toArray(new String[0]);
        setServiceInfo(info);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (placar == null || e.getPackageName() == null) return;
        String pacote = e.getPackageName().toString();
        boolean abriu = e.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED;
        if (!(abriu && apps.contains(pacote)) && !emSiteProibido(pacote)) return;
        boolean travado = placar.travado();
        if (travado) expulsa(pacote);
        if (placar.idade() > (travado ? VALIDADE_TRAVADO : VALIDADE)) busca(pacote);
    }

    private void busca(String pacote) {
        if (buscando || !placar.configurado()) return;
        buscando = true;
        boolean antes = placar.travado();
        fila.execute(() -> {
            try {
                placar.atualiza();
            } catch (Exception erro) {
                Log.w("Corrida", "sem resposta, fica como estava", erro);
            }
            tela.post(() -> {
                buscando = false;
                boolean agora = placar.travado();
                if (antes && !agora) avisa("Liberado, pode abrir de novo.");
                if (!antes && agora && naFrente(pacote)) expulsa(pacote);
            });
        });
    }

    private boolean naFrente(String pacote) {
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null || !pacote.contentEquals(raiz.getPackageName())) return false;
        return apps.contains(pacote) || emSiteProibido(pacote);
    }

    private void expulsa(String pacote) {
        long agora = SystemClock.elapsedRealtime();
        if (agora - ultimo < PAUSA) return;
        ultimo = agora;
        avisa(String.format("Travado: faltam %.0f%% de um livro.", Math.ceil(placar.falta() * 100)));
        if (apps.contains(pacote)) {
            performGlobalAction(GLOBAL_ACTION_HOME);
        } else {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Placar.SITE))
                .setPackage(pacote)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
    }

    private void avisa(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    private boolean emSiteProibido(String pacote) {
        boolean firefox = FIREFOXES.contains(pacote);
        if (!firefox && !CHROMES.contains(pacote)) return false;
        AccessibilityNodeInfo raiz = getRootInActiveWindow();
        if (raiz == null || !pacote.contentEquals(raiz.getPackageName())) return false;
        if (firefox) return barraFirefox(raiz);
        List<AccessibilityNodeInfo> barra = raiz.findAccessibilityNodeInfosByViewId(pacote + ":id/url_bar");
        return !barra.isEmpty() && proibido(barra.get(0));
    }

    private static boolean barraFirefox(AccessibilityNodeInfo raiz) {
        ArrayDeque<AccessibilityNodeInfo> nos = new ArrayDeque<>();
        nos.add(raiz);
        for (int i = 0; i < 400 && !nos.isEmpty(); i++) {
            AccessibilityNodeInfo no = nos.poll();
            String id = String.valueOf(no.getViewIdResourceName());
            if (id.equals(BARRA_FIREFOX) || id.endsWith(BARRA_ANTIGA)) return algumProibido(no);
            if ("android.webkit.WebView".contentEquals(String.valueOf(no.getClassName()))) continue;
            for (int f = 0; f < no.getChildCount(); f++) {
                AccessibilityNodeInfo filho = no.getChild(f);
                if (filho != null) nos.add(filho);
            }
        }
        return false;
    }

    private static boolean algumProibido(AccessibilityNodeInfo no) {
        if (proibido(no)) return true;
        for (int f = 0; f < no.getChildCount(); f++) {
            AccessibilityNodeInfo filho = no.getChild(f);
            if (filho != null && algumProibido(filho)) return true;
        }
        return false;
    }

    private static boolean proibido(AccessibilityNodeInfo no) {
        return Sites.algum(texto(no.getText())) || Sites.algum(texto(no.getContentDescription()));
    }

    private static String texto(CharSequence t) {
        return t == null ? null : t.toString();
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onDestroy() {
        if (placar != null) placar.prefs().unregisterOnSharedPreferenceChangeListener(mudou);
        ativo = null;
        fila.shutdownNow();
        super.onDestroy();
    }
}
