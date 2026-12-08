package ohi.andre.consolelauncher.commands.main.raw;

import android.content.Intent;
import android.net.Uri;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;

/**
 * Abre o Google Tradutor no navegador padrao.
 */
public class translate implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) throws Exception {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://translate.google.com/"));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            pack.context.startActivity(intent);
        } catch (Exception e) {
            return e.toString();
        }

        return null;
    }

    @Override
    public int[] argType() {
        return new int[0];
    }

    @Override
    public int priority() {
        return 2;
    }

    @Override
    public int helpRes() {
        return R.string.help_translate;
    }

    @Override
    public String onArgNotFound(ExecutePack info, int index) {
        return null;
    }

    @Override
    public String onNotArgEnough(ExecutePack info, int nArgs) {
        return null;
    }
}
