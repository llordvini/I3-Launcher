package ohi.andre.consolelauncher.tuils;

import android.content.Context;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Erros que antes eram engolidos em silencio. Cada erro vai para o logcat (tag "andre") e, uma vez
 * por sessao, para a home. Erros iguais nao se repetem, ha um limite por sessao e o que acontece
 * antes de a home existir (ou com ela fechada) fica guardado para ser mostrado depois.
 */
public final class ErrorLog {

    private static final int MAX_SHOWN = 8;
    private static final int MAX_PENDING = 20;

    private static final Set<String> seen = new HashSet<>();
    private static final List<String> pending = new ArrayList<>();

    private static Context appContext;
    private static boolean ready = false;
    private static int shown = 0;

    private ErrorLog() {}

    /** Registra uma excecao: logcat sempre; home uma vez por sessao. */
    public static synchronized void report(String where, Throwable e) {
        Tuils.log(e);

        String detail = e.getClass().getSimpleName();
        if (e.getMessage() != null) detail += ": " + e.getMessage();

        show(where + '|' + e.getClass().getName() + '|' + e.getMessage(), where + ": " + detail);
    }

    /** Mostra um aviso na home, uma vez por sessao. */
    public static synchronized void warn(String text) {
        show(text, text);
    }

    /** Chamado quando a home esta pronta: mostra o que ficou guardado. */
    public static synchronized void ready(Context context) {
        appContext = context.getApplicationContext();
        ready = true;

        for (String s : pending) Tuils.sendOutput(appContext, s);
        pending.clear();
    }

    /** Chamado quando a home fecha: novos avisos ficam guardados. */
    public static synchronized void stop() {
        ready = false;
    }

    /** Chamado a cada criacao da tela: erros iguais podem aparecer de novo depois de um reinicio. */
    public static synchronized void reset() {
        seen.clear();
        shown = 0;
    }

    private static void show(String key, String text) {
        if (!seen.add(key)) return;

        if (shown >= MAX_SHOWN) {
            if (shown == MAX_SHOWN) {
                shown++;
                emit("More errors were omitted. See all with: adb logcat -s andre");
            }
            return;
        }

        shown++;
        emit(text);
    }

    private static void emit(String text) {
        if (ready && appContext != null) {
            Tuils.sendOutput(appContext, text);
        } else if (pending.size() < MAX_PENDING) {
            pending.add(text);
        }
    }
}
