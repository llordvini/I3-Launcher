package ohi.andre.consolelauncher.tuils;

import android.graphics.Color;

import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Ui;

/** "ui dark": inverte os tons de cinza (branco vira preto). Cores com matiz, escolhidas pelo usuario, ficam como estao. */
public class Palette {

    public static int apply(int color) {
        if (color == Integer.MAX_VALUE || !XMLPrefsManager.getBoolean(Ui.dark_ui)) return color;

        int r = Color.red(color), g = Color.green(color), b = Color.blue(color);
        if (Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 24) return color;

        return Color.argb(Color.alpha(color), 255 - r, 255 - g, 255 - b);
    }

    public static int parse(String color) {
        return apply(Color.parseColor(color));
    }

    /** Camada de "opacity" sobre o fundo: 0 = preto, 1 = nada, 2 = branco. */
    public static int background(int base, float opacity) {
        float value = Math.max(0f, Math.min(2f, opacity));
        float a = Math.abs(value - 1f);
        int tone = value > 1f ? 255 : 0;

        float baseAlpha = Color.alpha(base) / 255f;
        float alpha = a + baseAlpha * (1 - a);
        if (alpha == 0) return Color.TRANSPARENT;

        return Color.argb(Math.round(alpha * 255),
                Math.round((tone * a + Color.red(base) * baseAlpha * (1 - a)) / alpha),
                Math.round((tone * a + Color.green(base) * baseAlpha * (1 - a)) / alpha),
                Math.round((tone * a + Color.blue(base) * baseAlpha * (1 - a)) / alpha));
    }
}
