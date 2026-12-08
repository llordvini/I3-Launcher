package ohi.andre.consolelauncher.commands.main.raw;

import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Ui;

/**
 * wallpaper on: o wallpaper do aparelho aparece atras do T-UI (system_wallpaper = true).
 * wallpaper off: fundo solido da cor bg_color (preto por padrao).
 * A mudanca vale na hora, sem reiniciar.
 */
public class wallpaper implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) throws Exception {
        String arg = pack.getString().trim();

        boolean on;
        if (arg.equalsIgnoreCase("on")) on = true;
        else if (arg.equalsIgnoreCase("off")) on = false;
        else return null;

        if (XMLPrefsManager.getBoolean(Ui.system_wallpaper) == on) {
            return null;
        }

        XMLPrefsManager.XMLPrefsRoot.UI.write(Ui.system_wallpaper, String.valueOf(on));
        LauncherActivity activity = (LauncherActivity) pack.context;
        activity.runOnUiThread(activity::applyAppearance);

        return "Wallpaper " + (on ? "on" : "off");
    }

    /** Texto de "help wallpaper on|off": o estado atual, so aqui. */
    public static String status(boolean wanted) {
        boolean current = XMLPrefsManager.getBoolean(Ui.system_wallpaper);
        String state = current ? "on" : "off (solid background)";
        if (current == wanted) return "Current state: the wallpaper is already " + state + ".";
        return "Current state: the wallpaper is " + state + ". This command turns it " + (wanted ? "on" : "off") + ".";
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
        return R.string.help_wallpaper;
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
