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
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
    private static final long PAUSA_APP = 500;
    private static final long PAUSA_SITE = 2_000;
    private static final int INSISTE = 5;

    private final ExecutorService fila = Executors.newSingleThreadExecutor();
    private final Handler tela = new Handler(Looper.getMainLooper());
    private final SharedPreferences.OnSharedPreferenceChangeListener mudou = (p, chave) -> {
        if (chave != null && (chave.startsWith(Apps.CHAVE) || chave.equals(Sites.CHAVE))) escolhe();
        if (Folga.CHAVE.equals(chave)) marcaFim();
    };
    private final Runnable olha = this::olha;
    private final Runnable fimDaFolga = this::fimDaFolga;
    private static Vigia ativo;
    private Placar placar;
    private Set<String> apps = Set.of();
    private Set<String> sites = Set.of();
    private boolean buscando;
    private long ultimo;
    private int vezes;
    private String expulso;

    @Override
    protected void onServiceConnected() {
        placar = new Placar(this);
        ativo = this;
        placar.prefs().registerOnSharedPreferenceChangeListener(mudou);
        escolhe();
        marcaFim();
    }

    static void escolheDeNovo() {
        if (ativo != null) ativo.escolhe();
    }

    private void marcaFim() {
        tela.removeCallbacks(fimDaFolga);
        if (placar.folga() > 0) tela.postDelayed(fimDaFolga, placar.folga());
    }

    private void fimDaFolga() {
        if (placar.folga() > 0) {
            marcaFim();
            return;
        }
        if (!placar.fecha()) return;
        for (AccessibilityWindowInfo j : getWindows()) {
            AccessibilityNodeInfo raiz = j.getRoot();
            String pacote = raiz == null ? "" : String.valueOf(raiz.getPackageName());
            if (naFrente(pacote)) {
                expulsa(pacote);
                return;
            }
        }
    }

    private void escolhe() {
        apps = new Apps(this, placar.prefs()).marcados();
        sites = new Sites(placar.prefs()).meus();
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
        boolean fecha = placar.fecha();
        boolean pego = apps.contains(pacote) ? abriu || fecha && naFrente(pacote) : emSiteProibido(pacote);
        if (!pego) return;
        if (fecha) expulsa(pacote);
        if (placar.idade() > (fecha ? VALIDADE_TRAVADO : VALIDADE)) busca(pacote);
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
                if (antes && !agora) avisa(getString(R.string.liberou));
                if (!antes && placar.fecha() && naFrente(pacote)) expulsa(pacote);
            });
        });
    }

    private boolean naFrente(String pacote) {
        return apps.contains(pacote) ? !janelas(pacote).isEmpty() : emSiteProibido(pacote);
    }

    private void olha() {
        String pacote = expulso;
        if (placar.fecha() && naFrente(pacote) && vezes < INSISTE) {
            vezes++;
            if (apps.contains(pacote)) performGlobalAction(GLOBAL_ACTION_HOME);
            expulsa(pacote);
        } else {
            vezes = 0;
        }
    }

    private void expulsa(String pacote) {
        boolean app = apps.contains(pacote);
        long pausa = app ? PAUSA_APP : PAUSA_SITE;
        long agora = SystemClock.elapsedRealtime();
        if (pacote.equals(expulso) && agora - ultimo < pausa) return;
        ultimo = agora;
        expulso = pacote;
        if (app) {
            startActivity(new Intent(this, Tela.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_TASK_ON_HOME));
        } else {
            int n = Regra.paginas(placar.falta());
            avisa(getResources().getQuantityString(R.plurals.para_liberar, n, n));
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Placar.SITE))
                .setPackage(pacote)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        tela.removeCallbacks(olha);
        tela.postDelayed(olha, pausa);
    }

    private void avisa(String texto) {
        Toast.makeText(this, texto, Toast.LENGTH_SHORT).show();
    }

    private boolean emSiteProibido(String pacote) {
        boolean firefox = FIREFOXES.contains(pacote);
        if (!firefox && !CHROMES.contains(pacote)) return false;
        for (AccessibilityNodeInfo raiz : janelas(pacote)) {
            if (firefox ? barraFirefox(raiz) : barraChrome(raiz, pacote)) return true;
        }
        return false;
    }

    private List<AccessibilityNodeInfo> janelas(String pacote) {
        List<AccessibilityNodeInfo> raizes = new ArrayList<>();
        for (AccessibilityWindowInfo j : getWindows()) {
            if (j.isInPictureInPictureMode()) continue;
            AccessibilityNodeInfo raiz = j.getRoot();
            if (raiz != null && pacote.contentEquals(String.valueOf(raiz.getPackageName()))) raizes.add(raiz);
        }
        return raizes;
    }

    private boolean barraChrome(AccessibilityNodeInfo raiz, String pacote) {
        List<AccessibilityNodeInfo> barra = raiz.findAccessibilityNodeInfosByViewId(pacote + ":id/url_bar");
        return !barra.isEmpty() && proibido(barra.get(0));
    }

    private boolean barraFirefox(AccessibilityNodeInfo raiz) {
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

    private boolean algumProibido(AccessibilityNodeInfo no) {
        if (proibido(no)) return true;
        for (int f = 0; f < no.getChildCount(); f++) {
            AccessibilityNodeInfo filho = no.getChild(f);
            if (filho != null && algumProibido(filho)) return true;
        }
        return false;
    }

    private boolean proibido(AccessibilityNodeInfo no) {
        return Endereco.trava(texto(no.getText()), sites) || Endereco.trava(texto(no.getContentDescription()), sites);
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
        tela.removeCallbacks(olha);
        tela.removeCallbacks(fimDaFolga);
        fila.shutdownNow();
        super.onDestroy();
    }
}
