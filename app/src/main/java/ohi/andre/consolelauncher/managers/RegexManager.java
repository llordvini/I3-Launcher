package ohi.andre.consolelauncher.managers;

import android.content.Context;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXParseException;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.tuils.StoppableThread;
import ohi.andre.consolelauncher.tuils.Tuils;

/**
 * Created by francescoandreuzzi on 04/10/2017.
 */

public class RegexManager {

    private final String PATH = "regex.xml", ROOT = "REGEX";
    private final String REGEX_LABEL = "regex", ID_ATTRIBUTE = "id";

    private List<Regex> regexes;

    public static RegexManager instance;

    public RegexManager(final Context context) {
        if(regexes != null) regexes.clear();
        else regexes = new ArrayList<>();

        new StoppableThread() {

            @Override
            public void run() {
                super.run();

                try {
                    File root = Tuils.getFolder();
                    if(root == null) {
                        Tuils.sendOutput(context, R.string.tuinotfound_rss);
                        return;
                    }

                    File file = new File(root, PATH);
                    if(!file.exists()) {
                        file.createNewFile();
                        XMLPrefsManager.resetFile(file, ROOT);
                    }

                    Object[] o;
                    try {
                        o = XMLPrefsManager.buildDocument(file, ROOT);
                        if(o == null) {
                            Tuils.sendXMLParseError(context, PATH);
                            return;
                        }
                    } catch (SAXParseException e) {
                        Tuils.sendXMLParseError(context, PATH, e);
                        return;
                    } catch (Exception e) {
                        Tuils.log(e);
                        return;
                    }

                    Element el = (Element) o[1];

                    List<Integer> busyIds = new ArrayList<>();

                    NodeList nodeList = el.getElementsByTagName(REGEX_LABEL);

                    Out:
                    for(int c = 0; c < nodeList.getLength(); c++) {
                        Element e = (Element) nodeList.item(c);

                        if(!e.hasAttribute(XMLPrefsManager.VALUE_ATTRIBUTE)) continue;
                        String value = e.getAttribute(XMLPrefsManager.VALUE_ATTRIBUTE);

                        int id;
                        try {
                            id = Integer.parseInt(e.getAttribute(ID_ATTRIBUTE));
                        } catch (Exception exc) {
                            continue;
                        }

                        for(int j = 0; j < busyIds.size(); j++) {
                            if((int) busyIds.get(j) == id) continue Out;
                        }

                        busyIds.add(id);

                        if(value != null && value.length() > 0) {
                            regexes.add(new Regex(value, id));
                        }
                    }
                } catch (Exception e) {
                    Tuils.log(e);
                    Tuils.toFile(e);
                    return;
                }
            }
        }.start();

        instance = this;
    }

    public Regex get(int id) {
        for(Regex r : regexes) {
            if(r.id == id) return r;
        }

        return null;
    }

    public void dispose() {
        if(regexes != null) {
            regexes.clear();
            regexes = null;
        }

        instance = null;
    }

    public static class Regex {
        public Pattern regex;
        public int id;

        public Regex(String value, int id) {
            this.regex = Pattern.compile(value);
            this.id = id;
        }
    }
}
