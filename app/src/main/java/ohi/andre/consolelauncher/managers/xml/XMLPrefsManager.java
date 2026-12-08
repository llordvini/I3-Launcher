package ohi.andre.consolelauncher.managers.xml;

import ohi.andre.consolelauncher.tuils.Palette;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsEntry;
import android.util.AtomicFile;
import android.content.Context;
import android.graphics.Color;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXParseException;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import ohi.andre.consolelauncher.tuils.ErrorLog;
import ohi.andre.consolelauncher.R;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsElement;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsList;
import ohi.andre.consolelauncher.managers.xml.classes.XMLPrefsSave;
import ohi.andre.consolelauncher.managers.xml.options.Behavior;
import ohi.andre.consolelauncher.managers.xml.options.Cmd;
import ohi.andre.consolelauncher.managers.xml.options.Suggestions;
import ohi.andre.consolelauncher.managers.xml.options.Theme;
import ohi.andre.consolelauncher.managers.xml.options.Toolbar;
import ohi.andre.consolelauncher.managers.xml.options.Ui;
import ohi.andre.consolelauncher.tuils.Tuils;

public class XMLPrefsManager {

    public static final String XML_DEFAULT = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n";
    public static final String VALUE_ATTRIBUTE = "value";

    private static DocumentBuilderFactory factory;
    private static DocumentBuilder builder;

    static {
        factory = DocumentBuilderFactory.newInstance();
        try {
            builder = factory.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            ErrorLog.report("XML reader", e);
        }
    }

    public enum XMLPrefsRoot implements XMLPrefsElement {

        THEME(Theme.values()) {
            @Override
            public String[] delete() {
                return new String[] {"notes_color", "notes_locked_color"};
            }
        },
        CMD(Cmd.values()) {
            @Override
            public String[] delete() {
                return new String[] {};
            }
        },
        TOOLBAR(Toolbar.values()) {
            @Override
            public String[] delete() {
                return new String[] {};
            }
        },
        UI(Ui.values()) {
            @Override
            public String[] delete() {
                return new String[] {"notes_size", "show_notes", "notes_index", "notes_header", "notes_footer", "notes_divider", "notes_max_lines", "show_scroll_notes_message", "show_cursor"};
            }
        },
        BEHAVIOR(Behavior.values()) {
            @Override
            public String[] delete() {
                return new String[] {"notes_sorting", "notes_allow_link"};
            }
        },
        SUGGESTIONS(Suggestions.values()) {
            @Override
            public String[] delete() {
                return new String[] {"app_suggestions_minrate", "contact_suggestions_minrate", "song_suggestions_minrate", "file_suggestions_minrate"};
            }
        };

//        notifications
//        apps
//        alias

        public String path;
        XMLPrefsList values;
        public List<XMLPrefsSave> enums;

        XMLPrefsRoot(XMLPrefsSave[] en) {
            this.values = new XMLPrefsList();

            this.enums = new ArrayList<>(Arrays.asList(en));
            this.path = this.name().toLowerCase() + ".xml";
        }

        @Override
        public void write(XMLPrefsSave save, String value) {
            set(new File(Tuils.getFolder(), path), save.label(), new String[] {VALUE_ATTRIBUTE}, new String[] {value});

            // mantem a copia em memoria igual ao arquivo, para valer sem reiniciar
            XMLPrefsEntry entry = values.get(save);
            if(entry != null) entry.value = value;
        }

        public XMLPrefsList getValues() {
            return values;
        }

        @Override
        public String path() {
            return path;
        }
    }

    private XMLPrefsManager() {}

    public static void dispose() {
        commonsLoaded = false;

        for(XMLPrefsRoot element : XMLPrefsRoot.values()) {
            element.values.list.clear();
        }
    }

    static boolean commonsLoaded = false;
    public static void loadCommons(Context context) {
        Tuils.init(context);

        if(commonsLoaded) return;
        commonsLoaded = true;

        File folder = Tuils.getFolder();
        if(folder == null) {
            ErrorLog.warn(context.getString(R.string.tuinotfound_xmlprefs));
            return;
        }

        // bundled default configuration (only for the files that do not exist yet)
        DefaultConfig.install(context, folder);

        for(XMLPrefsRoot element : XMLPrefsRoot.values()) {
            File file = new File(folder, element.path);
            if(!file.exists()) {
                resetFile(file, element.name());
            }

            Object[] o;
            try {
                o = buildDocument(file, element.name());
                if(o == null) {
                    Tuils.sendXMLParseError(context, element.path);
                    return;
                }
            } catch (SAXParseException e) {
                Tuils.sendXMLParseError(context, element.path, e);
                continue;
            } catch (Exception e) {
                Tuils.log(e);
                return;
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

//            we are keeping this because maybe there are some new values to write
            List<XMLPrefsSave> enums = new ArrayList<>(element.enums);

            String[] deleted = element.delete();
            boolean needToWrite = false;

            if(root == null) {
                ErrorLog.warn("File " + element.path + " is invalid: restored to default values");
                resetFile(file, element.name());
                try {
                    d = builder.parse(file);
                } catch (Exception e) {
                    ErrorLog.report("config " + element.path, e);
                }
                root = (Element) d.getElementsByTagName(element.name()).item(0);
            }
            NodeList nodes = root.getElementsByTagName("*");

            for(int count = 0; count < nodes.getLength(); count++) {
                Node node = nodes.item(count);
                String nn = node.getNodeName();

                String value;
                try {
                    value = node.getAttributes().getNamedItem(VALUE_ATTRIBUTE).getNodeValue();
                } catch (Exception e) {
                    continue;
                }

                boolean check = false;
                for(int en = 0; en < enums.size(); en++) {
                    XMLPrefsSave opt = enums.get(en);

                    if(opt.label().equals(nn)) {
                        XMLPrefsSave s = enums.remove(en);

                        String[] iv = s.invalidValues();
                        if(iv != null) {
                            for(String temp : iv) {
                                if(temp.equals(value)) {
                                    value = opt.defaultValue();

                                    Element em = (Element) node;
                                    em.setAttribute(VALUE_ATTRIBUTE, value);

                                    needToWrite = true;

                                    break;
                                }
                            }
                        }

                        element.values.add(nn, value);

                        check = true;
                        break;
                    }
                }

                if(!check && deleted != null) {
                    int index = Tuils.find(nn, deleted);
                    if(index != -1) {
                        deleted[index] = null;
                        Element e = (Element) node;
                        root.removeChild(e);

                        needToWrite = true;
                    }
                }

            }

            if(enums.size() == 0) {
                if(needToWrite) writeTo(d, file);
                continue;
            }

            for(XMLPrefsSave s : enums) {
                String value = s.defaultValue();

                Element em = d.createElement(s.label());
                em.setAttribute(VALUE_ATTRIBUTE, value);
                root.appendChild(em);

                element.values.add(s.label(), value);
            }

            writeTo(d, file);
        }
    }

    public static Object transform(String s, Class<?> c) throws Exception {
        if(s == null) throw new UnsupportedOperationException();

        if(c == int.class) return Integer.parseInt(s);
        if(c == Color.class) return Color.parseColor(s);
        if(c == boolean.class) return Boolean.parseBoolean(s);
        if(c == String.class) return s;
        if(c == float.class) return Float.parseFloat(s);
        if(c == double.class) return Double.parseDouble(s);
        if(c == File.class) {
            if(s.length() == 0) return null;

            File file = new File(s);
            if(!file.exists()) throw new UnsupportedOperationException();

            return file;
        }

        return Tuils.getDefaultValue(c);
    }

    public static float getFloat(XMLPrefsSave prefsSave) {
        return get(float.class, prefsSave);
    }

    public static int getInt(XMLPrefsSave prefsSave) {
        return get(int.class, prefsSave);
    }

    public static boolean getBoolean(XMLPrefsSave prefsSave) {
        return get(boolean.class, prefsSave);
    }

    public static int getColor(XMLPrefsSave prefsSave) {
        return Palette.apply(storedColor(prefsSave));
    }

    private static int storedColor(XMLPrefsSave prefsSave) {
        if(prefsSave.parent() == null) return Integer.MAX_VALUE;

        try {
            return (int) transform(prefsSave.parent().getValues().get(prefsSave).value, Color.class);
        } catch (Exception e) {
            String def = prefsSave.defaultValue();
            if(def == null || def.length() == 0) {
                return Integer.MAX_VALUE;
            }

            try {
                return (int) transform(def, Color.class);
            } catch (Exception e1) {
                return Integer.MAX_VALUE;
            }
        }
    }

    public static <T> T get(Class<T> c, XMLPrefsRoot root, String s) {
        try {
            return (T) transform(root.getValues().get(s).value, c);
        } catch (Exception e) {
            return null;
        }
    }

    public static <T> T get(Class<T> c, XMLPrefsSave prefsSave) {
        try {
            return (T) transform(prefsSave.parent().getValues().get(prefsSave).value, c);
        } catch (Exception e) {
            Tuils.log(e);
//            this will happen if the option is not found
            try {
                return (T) transform(prefsSave.defaultValue(), c);
            } catch (Exception e1) {
                Tuils.log(e1);
//                attempts to get a default value for the given type, as we say in italian, "the last beach"
                return Tuils.getDefaultValue(c);
            }
        }
    }

    public static String get(XMLPrefsSave prefsSave) {
        return get(String.class, prefsSave);
    }

    public static String get(XMLPrefsRoot root, String s) {
        return get(String.class, root, s);
    }

    static final Pattern p1 = Pattern.compile(">");
    static final Pattern p3 = Pattern.compile("\n\n");
    static final String p1s = ">" + Tuils.NEWLINE;
    static final String p3s = Tuils.NEWLINE;

    public static String fixNewlines(String s) {
        s = p1.matcher(s).replaceAll(p1s);
        s = p3.matcher(s).replaceAll(p3s);
        return s;
    }

//    rootName is needed in order to rebuild the file if it's corrupted
//    [0] = document
//    [1] = root
    public static Object[] buildDocument(File file, String rootName) throws Exception {
        recover(file);
        if(!file.exists()) {
            resetFile(file, rootName);
        }

        Document d;
        try {
            d = builder.parse(file);
        } catch (Exception e) {
            Tuils.log(e);

            int nOfBytes = Tuils.nOfBytes(file);
            if(nOfBytes == 0 && rootName != null) {
                XMLPrefsManager.resetFile(file, rootName);
                d = builder.parse(file);
            } else return null;
        }

        Element r = d.getDocumentElement();
        return new Object[] {d, r};
    }

    // Android 10 ou anterior: uma gravacao interrompida deixa a copia anterior em ".bak"
    private static void recover(File f) {
        File backup = new File(f.getPath() + ".bak");
        if(backup.exists()) {
            f.delete();
            backup.renameTo(f);
        }
    }

    // grava sem destruir a versao anterior se algo falhar no meio
    private static synchronized void writeAtomically(File f, String content) throws IOException {
        AtomicFile atomic = new AtomicFile(f);
        FileOutputStream stream = atomic.startWrite();
        try {
            stream.write(content.getBytes());
            atomic.finishWrite(stream);
        } catch (IOException e) {
            atomic.failWrite(stream);
            throw e;
        }
    }

    public static void writeTo(Document d, File f) {
        try {
            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();

            DOMSource source = new DOMSource(d);
            StringWriter writer = new StringWriter();
            StreamResult result = new StreamResult(writer);
            transformer.transform(source, result);

            String s = fixNewlines(writer.toString());

            writeAtomically(f, s);
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    public static String set(File file, String elementName, String[] attributeNames, String[] attributeValues) {
        return set(file, elementName, null, null, attributeNames, attributeValues, true);
    }

    public static String set(File file, String elementName, String[] thatHasThose, String[] forValues, String[] attributeNames, String[] attributeValues, boolean addIfNotFound) {
        String[][] values = new String[1][attributeValues.length];
        values[0] = attributeValues;

        return setMany(file, new String[] {elementName}, thatHasThose, forValues, attributeNames, values, addIfNotFound);
    }

    public static String setMany(File file, String elementNames[], String[] thatHasThose, String[] forValues, String[] attributeNames, String[][] attributeValues, boolean addIfNotFound) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Tuils.EMPTYSTRING;
            } catch (Exception e) {
                Tuils.log(e);
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            if(d == null || root == null) {
                return Tuils.EMPTYSTRING;
            }

            int nFound = 0;

            Main:
            for(int c = 0; c < elementNames.length; c++) {
                NodeList nodes = root.getElementsByTagName(elementNames[c]);

                Nodes:
                for(int j = 0; j < nodes.getLength(); j++) {
                    Node n = nodes.item(j);
                    if(n.getNodeType() == Node.ELEMENT_NODE) {
                        Element e = (Element) n;

                        if(!checkAttributes(e, thatHasThose, forValues, false)) {
                            continue Nodes;
                        }

                        nFound++;

                        for(int a = 0; a < attributeNames.length; a++) {
                            e.setAttribute(attributeNames[a], attributeValues[c][a]);
                        }

                        elementNames[c] = null;

                        continue Main;
                    }
                }
            }

            if(nFound < elementNames.length) {
                for (int count = 0; count < elementNames.length; count++) {
                    if (elementNames[count] == null || elementNames[count].length() == 0) continue;

                    if (!addIfNotFound) continue;

                    Element element = d.createElement(elementNames[count]);
                    for (int c = 0; c < attributeNames.length; c++) {
                        if (attributeValues[count][c] == null) continue;
                        element.setAttribute(attributeNames[c], attributeValues[count][c]);
                    }
                    root.appendChild(element);
                }
            }

            writeTo(d, file);

            if(nFound == 0) return Tuils.EMPTYSTRING;
            return null;
        } catch (Exception e) {
            Tuils.log(e);
            Tuils.toFile(e);
            return e.toString();
        }
    }

//    return "" if node not found, null if all good
    public static String removeNode(File file, String nodeName) {
        return removeNode(file, nodeName, null, null);
    }

    public static String removeNode(File file, String nodeName, String[] thatHasThose, String[] forValues) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Tuils.EMPTYSTRING;
            } catch (Exception e) {
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            Node n = findNode(root, nodeName, thatHasThose, forValues);
            if(n == null) return Tuils.EMPTYSTRING;

            root.removeChild(n);
            writeTo(d, file);

            return null;
        } catch (Exception e) {
            return e.toString();
        }
    }

    public static String removeNode(File file, String[] thatHasThose, String[] forValues, boolean alsoNotFound, boolean all) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return Tuils.EMPTYSTRING;
            } catch (Exception e) {
                return e.toString();
            }

            Document d = (Document) o[0];
            Element root = (Element) o[1];

            NodeList list = root.getElementsByTagName("*");

            boolean check = false;

            for(int c = 0; c < list.getLength(); c++) {
                Node n = list.item(c);

                if(!(n instanceof Element)) continue;
                Element e = (Element) n;

                if(checkAttributes(e, thatHasThose, forValues, alsoNotFound)) {
                    check = true;
                    root.removeChild(n);
                    if(!all) break;
                }
            }

            writeTo(d, file);

            return check ? null : Tuils.EMPTYSTRING;
        } catch (Exception e) {
            return e.toString();
        }
    }

    public static Node findNode(File file, String nodeName, String[] thatHasThose, String[] forValues) {
        try {
            Object[] o;
            try {
                o = buildDocument(file, null);
                if(o == null) return null;
            } catch (Exception e) {
                return null;
            }

            Element root = (Element) o[1];

            return findNode(root, nodeName, thatHasThose, forValues);
        } catch (Exception e) {
            return null;
        }
    }

//    useful only if you're looking for a single node
    public static Node findNode(Element root, String nodeName, String[] thatHasThose, String[] forValues) {
        NodeList nodes = root.getElementsByTagName(nodeName);
        for(int j = 0; j < nodes.getLength(); j++) if(checkAttributes((Element) nodes.item(j), thatHasThose, forValues, false)) return nodes.item(j);
        return null;
    }

    public static Node findNode(Element root, String nodeName) {
        return findNode(root, nodeName, null, null);
    }

    private static boolean checkAttributes(Element e, String[] thatHasThose, String[] forValues, boolean alsoIfAttributeNotFound) {
        if(thatHasThose != null && forValues != null && thatHasThose.length == forValues.length) {
            for(int a = 0; a < thatHasThose.length; a++) {
                if(!e.hasAttribute(thatHasThose[a])) return alsoIfAttributeNotFound;
                if(!forValues[a].equals(e.getAttribute(thatHasThose[a]))) return false;
            }
        }
        return true;
    }

    public static boolean resetFile(File f, String name) {
        try {
            writeAtomically(f, XML_DEFAULT + "<" + name + ">\n" + "</" + name + ">\n");
            return true;
        } catch (Exception e) {
            Tuils.log(e);
            return false;
        }
    }

    public static String getStringAttribute(Element e, String attribute) {
        return e.hasAttribute(attribute) ? e.getAttribute(attribute) : null;
    }

    public static boolean getBooleanAttribute(Element e, String attribute) {
        String s = getStringAttribute(e, attribute);
        return s != null && Boolean.parseBoolean(s);

    }

    public static int getIntAttribute(Element e, String attribute) {
        try {
            return Integer.parseInt(getStringAttribute(e, attribute));
        } catch (Exception ex) {
            return -1;
        }
    }

    public static class IdValue {
        public String value;
        public int id;

        public IdValue(String value, int id) {
            this.value = value;
            this.id = id;
        }
    }

//
//
//
//
//

//
//
//
//
//
//            new SimpleMutableEntry("defaultSearch", Cmd.default_search)
//
}
