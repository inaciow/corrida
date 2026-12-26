package io.github.inaciow.corrida;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

final class Apps {
    static final String CHAVE = "app:";

    private static final Set<Integer> CATEGORIAS = Set.of(
        ApplicationInfo.CATEGORY_GAME, ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_VIDEO);

    record App(String nome, ApplicationInfo info, boolean marcado) {
        String pacote() {
            return info.packageName;
        }
    }

    private final Context c;
    private final SharedPreferences p;

    Apps(Context c, SharedPreferences p) {
        this.c = c;
        this.p = p;
    }

    List<App> todos() {
        PackageManager pm = c.getPackageManager();
        TreeMap<String, App> lista = new TreeMap<>();
        for (ResolveInfo r : abrem()) {
            ApplicationInfo i = r.activityInfo.applicationInfo;
            lista.put(i.packageName, new App(i.loadLabel(pm).toString(), i, marcado(i)));
        }
        return lista.values().stream()
            .sorted(Comparator.comparing((App a) -> !a.marcado).thenComparing(App::nome, String.CASE_INSENSITIVE_ORDER))
            .collect(Collectors.toList());
    }

    Set<String> marcados() {
        Set<String> nomes = new HashSet<>();
        for (ResolveInfo r : abrem()) {
            if (marcado(r.activityInfo.applicationInfo)) nomes.add(r.activityInfo.packageName);
        }
        return nomes;
    }

    void marca(String pacote, boolean sim) {
        p.edit().putBoolean(CHAVE + pacote, sim).apply();
    }

    private List<ResolveInfo> abrem() {
        Intent abre = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> lista = c.getPackageManager().queryIntentActivities(abre, 0);
        lista.removeIf(r -> r.activityInfo.packageName.equals(c.getPackageName()));
        return lista;
    }

    private boolean marcado(ApplicationInfo i) {
        return Parecidos.sempre(i.packageName) || p.getBoolean(CHAVE + i.packageName,
            Parecidos.distrai(i.packageName, CATEGORIAS.contains(i.category)));
    }
}
