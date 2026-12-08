package ohi.andre.consolelauncher.managers.xml;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

import ohi.andre.consolelauncher.tuils.Tuils;

/**
 * Installs the bundled default configuration (assets/default_config): theme, ui, behavior,
 * suggestions, notifications, aliases and so on. A file is written only when it does not exist,
 * so what the user changed, or any other theme applied later, is never overwritten.
 */
public class DefaultConfig {

    private static final String ASSET_DIR = "default_config";

    public static void install(Context context, File folder) {
        try {
            String[] names = context.getAssets().list(ASSET_DIR);
            if(names == null) return;

            for(String name : names) {
                File out = new File(folder, name);
                if(out.exists()) continue;

                InputStream in = null;
                FileOutputStream os = null;
                try {
                    in = context.getAssets().open(ASSET_DIR + "/" + name);
                    os = new FileOutputStream(out);

                    byte[] buffer = new byte[4096];
                    int n;
                    while((n = in.read(buffer)) > 0) os.write(buffer, 0, n);
                } finally {
                    if(in != null) in.close();
                    if(os != null) os.close();
                }
            }
        } catch (Exception e) {
            Tuils.log(e);
        }
    }
}
