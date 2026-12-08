package ohi.andre.consolelauncher.commands.main.raw;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.commands.CommandAbstraction;
import ohi.andre.consolelauncher.commands.ExecutePack;
import ohi.andre.consolelauncher.commands.main.MainPack;
import ohi.andre.consolelauncher.tuils.Tuils;

public class help implements CommandAbstraction {

    @Override
    public String exec(ExecutePack pack) throws Exception {
        MainPack info = (MainPack) pack;
        CommandAbstraction cmd = info.get(CommandAbstraction.class);
        int res = cmd == null ? R.string.output_commandnotfound : cmd.helpRes();
        String out = "Priority: " + info.cmdPrefs.getPriority(cmd) + Tuils.NEWLINE + info.res.getString(res);

        // estado atual so aparece aqui: "help i3" e "help wallpaper on|off"
        String extra = extra(info, cmd);
        if (extra != null) out += Tuils.NEWLINE + extra;
        return out;
    }

    private static String extra(MainPack info, CommandAbstraction cmd) {
        if (cmd == null) return null;

        String[] tokens = info.lastCommand == null ? new String[0] : info.lastCommand.trim().split("\\s+");

        if (cmd instanceof i3) {
            return i3.isDefaultLauncher(info.context)
                    ? "Current state: I3 Launcher is the default launcher."
                    : "Current state: I3 Launcher is not the default launcher.";
        }

        if (cmd instanceof wallpaper && tokens.length >= 3) {
            if (tokens[2].equalsIgnoreCase("on")) return wallpaper.status(true);
            if (tokens[2].equalsIgnoreCase("off")) return wallpaper.status(false);
        }

        return null;
    }

    @Override
    public int helpRes() {
        return R.string.help_help;
    }

    @Override
    public int[] argType() {
        return new int[]{CommandAbstraction.COMMAND};
    }

    @Override
    public int priority() {
        return 5;
    }

    @Override
    public String onNotArgEnough(ExecutePack pack, int nArgs) {
        MainPack info = (MainPack) pack;
        List<String> toPrint = new ArrayList<>(Arrays.asList(info.commandGroup.getCommandNames()));

        Collections.sort(toPrint, Tuils::alphabeticCompare);

        Tuils.addPrefix(toPrint, Tuils.DOUBLE_SPACE);
        Tuils.addSeparator(toPrint, Tuils.TRIBLE_SPACE);
        Tuils.insertHeaders(toPrint, true);

        return Tuils.toPlanString(toPrint, "");
    }

    @Override
    public String onArgNotFound(ExecutePack pack, int index) {
        MainPack info = (MainPack) pack;
        return info.res.getString(R.string.output_commandnotfound);
    }

}
