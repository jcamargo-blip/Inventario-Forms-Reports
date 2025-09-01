import javax.xml.parsers.*;
import javax.xml.xpath.*;
import org.w3c.dom.*;
import java.io.*;
import java.util.*;
import oracle.forms.jdapi.*;

public class InventarioFormas {

    static class FormStats {
        int numBloques;
        int totalItems;
        int visibles;
        int masters;
        int details;
        int programUnits;
        boolean tieneMenus;
        Set<String> found = new TreeSet<>();
    }

    public static void main(String[] args) throws Exception {
		
		int forma = 1;

        System.setOut(new PrintStream(System.out, true, "UTF-8"));

        if (args.length != 1) {
            System.out.println("Uso: java -Dfile.encoding=UTF-8 AnalizarFormasCarpeta <ruta_directorio>");
            return;
        }

        File dir = new File(args[0]);
        if (!dir.exists() || !dir.isDirectory()) {
            System.err.println("No se encuentra el directorio: " + dir.getAbsolutePath());
            return;
        }

        File[] files = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".xml") || name.toLowerCase().endsWith(".fmb"));
        if (files == null || files.length == 0) {
            System.out.println("No se encontraron archivos .xml ni .fmb en " + dir.getAbsolutePath());
            return;
        }

        for (File file : files) {
            FormStats stats = new FormStats();

            if (file.getName().toLowerCase().endsWith(".xml")) {
                procesarXML(file, stats);
				clasificar(stats);
				System.out.println("===============================");
            } else if (file.getName().toLowerCase().endsWith(".fmb")) {
				System.out.println("\n===============================");
				System.out.println("Procesando forma #" + forma + "  " + file.getName());
				forma ++;
                procesarFMB(file, stats);
            }
        }
    }

    // ---------------- ARCHIVOS .FMB ----------------
    public static void procesarFMB(File fmbFile, FormStats stats) throws Exception {
        FormModule formModule = FormModule.open(fmbFile.getAbsolutePath());

        int visibles = 0;
        JdapiIterator blcks = formModule.getBlocks();
        while (blcks.hasNext()) {
            Block bl = (Block) blcks.next();
            JdapiIterator itms = bl.getItems();
            while (itms.hasNext()) {
                Item it = (Item) itms.next();
                boolean visible = it.getBooleanProperty(JdapiTypes.VISIBLE_PTID);
                if (visible) visibles++;
            }
        }
        stats.visibles = visibles;
        System.out.println("Numero de items visibles: " + visibles);

        formModule.destroy();
    }

    // ---------------- ARCHIVOS .XML ----------------
    public static void procesarXML(File xmlFile, FormStats stats) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(xmlFile);

        XPathFactory xpf = XPathFactory.newInstance();
        XPath xp = xpf.newXPath();

        List<Node> blocks = findByTypeOrTag(doc, xp, "BLOCK");
        stats.numBloques = blocks.size();

        List<Node> items = findByTypeOrTag(doc, xp, "ITEM");
        stats.totalItems = items.size();

        List<Node> menus = new ArrayList<>();
        menus.addAll(findByTypeOrTag(doc, xp, "MENU"));
        menus.addAll(findByTypeOrTag(doc, xp, "MENU_MODULE"));
        menus = dedup(menus);
        stats.tieneMenus = menus.size() > 0;

        List<Node> relations = findByTypeOrTag(doc, xp, "RELATION");
        Set<String> masters = new HashSet<>();
        Set<String> details = new HashSet<>();
        for (Node r : relations) {
            NamedNodeMap at = r.getAttributes();
            if (at != null) {
                for (int i = 0; i < at.getLength(); i++) {
                    Node a = at.item(i);
                    String an = a.getNodeName().toLowerCase();
                    String av = a.getNodeValue();
                    if (av == null) continue;
                    if (an.contains("master")) masters.add(av);
                    if (an.contains("detail")) details.add(av);
                }
            }
        }
        stats.masters = masters.size();
        stats.details = details.size();

        List<Node> programUnits = new ArrayList<>();
        programUnits.addAll(findByTypeOrTag(doc, xp, "PROGRAM_UNIT"));
        programUnits.addAll(findByTypeOrTag(doc, xp, "PROGRAMUNIT"));
        stats.programUnits = dedup(programUnits).size();

        String allText = safe(doc.getDocumentElement().getTextContent()).toLowerCase();
        String[] keywords = {"webutil", "ole", "excel", "word", "msword", "outlook", "activex", "office",
                "xls", "xlsx", "csv", "webutil_client", "webutil.file", "webutil_host"};
        for (String k : keywords) if (allText.contains(k)) stats.found.add(k);

        System.out.println("Numero de bloques: " + stats.numBloques);
        System.out.println("Numero total de items: " + stats.totalItems);
        System.out.println("Tiene menus: " + (stats.tieneMenus ? "Si" : "No"));
        System.out.println("  Bloques MAESTROS: " + stats.masters);
        System.out.println("  Bloques DETALLE: " + stats.details);
        System.out.println("Program Units: " + stats.programUnits);
        if (!stats.found.isEmpty()) {
            System.out.println("Interaccion con Office/WebUtil/OLE detectada: Si");
            System.out.println("Palabras claves: " + String.join(", ", stats.found));
        }
    }

    // ---------------- CLASIFICACIÓN SEGÚN CRITERIOS ----------------
    private static void clasificar(FormStats stats) {
        String categoria;

        if (stats.numBloques <= 2) {
            categoria = "Baja";
        } else if (stats.numBloques <= 4) {
            categoria = "Media";
        } else {
            categoria = "Alta";
        }

        boolean subeAlta = false;
        boolean subeMedia = false;

        if (stats.visibles > 30) {
            subeAlta = true;
        } else if (stats.visibles > 10 && categoria.equals("Baja")) {
            subeMedia = true;
        }

        if (stats.masters > 0 && stats.details > 0 && categoria.equals("Baja")) {
            subeMedia = true;
        }
		
		if (stats.programUnits > 0 && categoria.equals("Baja")){
			subeMedia = true;
		}

        if (!stats.found.isEmpty()) subeAlta = true;

        if (subeAlta) {
            categoria = "Alta";
        } else if (subeMedia && categoria.equals("Baja")) {
            categoria = "Media";
        }

        System.out.println("\nClasificacion segun criterios: " + categoria);
    }
	// ----------------- FIND BY TAG OR TYPE PARA LAS ETIQUETAS ----------------------
    private static List<Node> findByTypeOrTag(Document doc, XPath xp, String tokenUpper) throws Exception {
        String UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String LOWER = "abcdefghijklmnopqrstuvwxyz";

        String byTag = "//*[translate(local-name(),'" + LOWER + "','" + UPPER + "')='" + tokenUpper + "']";
        String byTypeAttr = "//*[@Type='" + tokenUpper + "' or @type='" + tokenUpper + "']";
        String byObjectTypeChild =
                "//*[translate(local-name(),'" + LOWER + "','" + UPPER + "')='OBJECT' and " +
                        " (./*[translate(local-name(),'" + LOWER + "','" + UPPER + "')='TYPE' and " +
                        "  (translate(text(),'" + LOWER + "','" + UPPER + "')='" + tokenUpper + "')])]";

        Set<Node> set = new LinkedHashSet<>();
        addAll(set, (NodeList) xp.evaluate(byTag, doc, XPathConstants.NODESET));
        addAll(set, (NodeList) xp.evaluate(byTypeAttr, doc, XPathConstants.NODESET));
        addAll(set, (NodeList) xp.evaluate(byObjectTypeChild, doc, XPathConstants.NODESET));
        return new ArrayList<>(set);
    }
	// ------------- AGREGAR LOS NODOS DE UNA LISTA AL CONJUNTO DADO -----------
    private static void addAll(Set<Node> set, NodeList nl) {
        if (nl == null) return;
        for (int i = 0; i < nl.getLength(); i++) set.add(nl.item(i));
    }
	// ------------- LIMPIAR LISTA DE NODOS REPETIDOS ------------
    private static List<Node> dedup(List<Node> in) {
        return new ArrayList<>(new LinkedHashSet<>(in));
    }
	// ------------- EVITAR EL NULL POINTER EXCEPTION -------------
    private static String safe(String s) { return s == null ? "" : s; }
}
