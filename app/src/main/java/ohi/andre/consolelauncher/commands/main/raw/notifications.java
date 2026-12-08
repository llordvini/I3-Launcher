package ohi.andre.consolelauncher.commands.main.raw;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.managers.notifications.NotificationService;

/** Atalho para a tela de acesso a notificacoes ("ler, responder e controlar notificacoes"). */
public class notifications implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) throws Exception {
        Context context = pack.context;

        // Android 11 ou superior: abre direto a pagina do I3
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                Intent detail = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS);
                detail.putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        new ComponentName(context, NotificationService.class).flattenToString());
                detail.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(detail);
                return null;
            } catch (Exception e) {
                // abre a lista geral abaixo
            }
        }

        try {
            Intent list = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            list.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(list);
        } catch (Exception e) {
            return context.getString(R.string.no_notification_access);
        }
        return null;
    }

    @Override
    public int[] argType() {
        return new int[0];
    }

    @Override
    public int priority() {
        return 3;
    }

    @Override
    public int helpRes() {
        return R.string.help_notifications;
    }

    @Override
    public String onArgNotFound(ExecutePack pack, int indexNotFound) {
        return null;
    }

    @Override
    public String onNotArgEnough(ExecutePack pack, int nArgs) {
        return null;
    }
}
