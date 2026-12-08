package ohi.andre.consolelauncher.commands.main.raw;

import ohi.andre.consolelauncher.LauncherActivity;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.commands.main.MainPack;
import ohi.andre.consolelauncher.commands.main.specific.ParamCommand;
import ohi.andre.consolelauncher.managers.TerminalManager;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Ui;
import ohi.andre.consolelauncher.tuils.Tuils;

public class ui extends ParamCommand {

    private enum Param implements ohi.andre.consolelauncher.commands.main.Param {

        dark, light;

        static Param get(String p) {
            // aceita "-dark" e "dark"
            String name = p.startsWith(Tuils.MINUS) ? p.substring(1) : p;
            for (Param param : values()) if (param.name().equalsIgnoreCase(name)) return param;
            return null;
        }

        static String[] labels() {
            Param[] ps = values();
            String[] ss = new String[ps.length];
            for (int i = 0; i < ps.length; i++) ss[i] = ps[i].label();
            return ss;
        }

        @Override
        public int[] args() {
            return new int[0];
        }

        @Override
        public String exec(ExecutePack pack) {
            boolean wanted = this == dark;
            if (XMLPrefsManager.getBoolean(Ui.dark_ui) == wanted) return current();

            XMLPrefsManager.XMLPrefsRoot.UI.write(Ui.dark_ui, String.valueOf(wanted));
            TerminalManager.discardState();
            ((LauncherActivity) pack.context).reload();
            return null;
        }

        @Override
        public String label() {
            return Tuils.MINUS + name();
        }

        @Override
        public String onNotArgEnough(ExecutePack pack, int n) {
            return pack.context.getString(R.string.help_ui);
        }

        @Override
        public String onArgNotFound(ExecutePack pack, int index) {
            return pack.context.getString(R.string.help_ui);
        }
    }

    private static String current() {
        return "Current UI: " + (XMLPrefsManager.getBoolean(Ui.dark_ui) ? "dark" : "light");
    }

    @Override
    public String[] params() {
        return Param.labels();
    }

    @Override
    protected ohi.andre.consolelauncher.commands.main.Param paramForString(MainPack pack, String param) {
        return Param.get(param);
    }

    @Override
    protected String doThings(ExecutePack pack) {
        return null;
    }

    @Override
    public int priority() {
        return 3;
    }

    @Override
    public int helpRes() {
        return R.string.help_ui;
    }

    @Override
    public String onNotArgEnough(ExecutePack pack, int nArgs) {
        return current() + "\n\n" + pack.context.getString(helpRes());
    }
}
