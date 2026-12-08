package ohi.andre.consolelauncher.commands.main.raw;

import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Ui;

public class opacity implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) throws Exception {
        float value;
        try {
            value = Float.parseFloat(pack.getString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return pack.context.getString(helpRes());
        }
        // "!(dentro do intervalo)" tambem recusa NaN
        if (!(value >= 0f && value <= 2f)) return pack.context.getString(helpRes());

        XMLPrefsManager.XMLPrefsRoot.UI.write(Ui.background_opacity, String.valueOf(value));

        LauncherActivity activity = (LauncherActivity) pack.context;
        activity.runOnUiThread(activity::applyAppearance);
        return current();
    }

    private static String current() {
        return "Current opacity: " + XMLPrefsManager.get(Ui.background_opacity);
    }

    @Override
    public int[] argType() {
        return new int[] {CommandAbstraction.PLAIN_TEXT};
    }

    @Override
    public int priority() {
        return 3;
    }

    @Override
    public int helpRes() {
        return R.string.help_opacity;
    }

    @Override
    public String onArgNotFound(ExecutePack pack, int indexNotFound) {
        return pack.context.getString(helpRes());
    }

    @Override
    public String onNotArgEnough(ExecutePack pack, int nArgs) {
        return current() + "\n\n" + pack.context.getString(helpRes());
    }
}
