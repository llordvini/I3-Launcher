package ohi.andre.consolelauncher.tuils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Theme;
import ohi.andre.consolelauncher.managers.xml.options.Ui;

/**
 * Shows a piece of the terminal text in a selectable dialog (black background, white text),
 * so that part of it can be selected and copied with the standard Android handles,
 * or copied all at once.
 */
public class CopyDialog {

    // text between blank lines around the given offset
    public static String paragraphAt(String full, int off) {
        if (full == null || full.length() == 0) return "";

        if (off >= full.length()) off = full.length() - 1;
        if (off < 0) off = 0;

        // if we are on a line break, move back to the last visible character
        while (off > 0 && full.charAt(off) == '\n') off--;

        int start = full.lastIndexOf("\n\n", off);
        start = start == -1 ? 0 : start + 2;

        int end = full.indexOf("\n\n", off);
        if (end == -1) end = full.length();

        if (start >= end) return "";
        return full.substring(start, end).trim();
    }

    public static void show(final Context context, String raw) {
        final String text = raw == null ? "" : raw.trim();
        if (text.length() == 0) return;

        try {
            final float density = context.getResources().getDisplayMetrics().density;
            int pad = (int) (16 * density);

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            // sem fundo proprio: assim a moldura da janela (abaixo) aparece em volta de tudo, e nao so perto dos botoes

            TextView tv = new TextView(context);
            tv.setText(text);
            tv.setTextIsSelectable(true);
            tv.setTypeface(Typeface.MONOSPACE);
            tv.setTextSize(14);
            tv.setTextColor(Palette.apply(Color.WHITE));
            tv.setHighlightColor(0x664FC3F7);
            tv.setPadding(pad, pad, pad, pad);

            ScrollView scroll = new ScrollView(context);
            scroll.addView(tv);
            root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            final AlertDialog dialog = new AlertDialog.Builder(context)
                    .setView(root)
                    .setPositiveButton("Copiar tudo", (dlg, which) -> copy(context, text))
                    .setNegativeButton("Fechar", null)
                    .create();

            dialog.setOnShowListener(dlg -> {
                // black window with a thin gray border (so it can be seen over the black screen)
                Window window = dialog.getWindow();
                if (window != null) {
                    // mesma moldura da home: cor de output_frame_color, espessura e cantos de bgrect_params
                    int strokeColor = 0xFF333333;
                    try {
                        String c = XMLPrefsManager.get(Theme.output_frame_color);
                        if (!(c.startsWith("#00") && c.length() == 9)) strokeColor = Color.parseColor(c);
                    } catch (Exception e) {
                        // fica o cinza escuro padrao
                    }

                    int strokeWidth = 2, cornerRadius = 0;
                    try {
                        String[] params = XMLPrefsManager.get(Ui.bgrect_params).split(",");
                        strokeWidth = Integer.parseInt(params[0].trim());
                        cornerRadius = Integer.parseInt(params[1].trim());
                    } catch (Exception e) {
                        // ficam 2 e 0
                    }

                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(Palette.apply(Color.BLACK));
                    bg.setCornerRadius(cornerRadius);
                    bg.setStroke(strokeWidth, strokeColor);
                    window.setBackgroundDrawable(bg);
                }

                Button positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (positive != null) positive.setTextColor(Palette.apply(Color.WHITE));

                Button negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
                if (negative != null) negative.setTextColor(Palette.apply(Color.WHITE));
            });

            dialog.show();
        } catch (Exception e) {
            // could not show the dialog: copy everything directly
            copy(context, text);
        }
    }

    private static void copy(Context context, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("I3 Launcher", text));

            Toast.makeText(context, "Copiado", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Tuils.log(e);
        }
    }
}
