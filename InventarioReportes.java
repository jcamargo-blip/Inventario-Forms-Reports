import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.*;
import org.w3c.dom.Document;
import java.io.File;

public class InventarioReportes {

    public static void main(String[] args) throws Exception {
		
		int contadorReportes = 1;
        if (args.length != 1) {
            System.out.println("Uso:");
            System.out.println("  java -Dfile.encoding=UTF-8 ReportXMLAnalyzer <ruta_xml_o_directorio>");
            return;
        }

        File f = new File(args[0]);
        if (!f.exists()) {
            System.err.println("No existe: " + f.getAbsolutePath());
            return;
        }

        if (f.isDirectory()) {
            File[] xmls = f.listFiles((d, name) -> name.toLowerCase().endsWith(".xml"));
            if (xmls == null || xmls.length == 0) {
                System.out.println("No hay .xml en " + f.getAbsolutePath());
                return;
            }
            for (File x : xmls) {
                System.out.println("\n==============================");
				System.out.println("Reporte #" + contadorReportes);
                System.out.println("Archivo: " + x.getName());
                analizar(x);
				contadorReportes++;
            }
        } else {
            analizar(f);
        }
    }
	// ----------------- ARCHIVOS .XML -----------------
    private static void analizar(File xmlFile) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(xmlFile);

        XPath xp = XPathFactory.newInstance().newXPath();

        String name = evalString(xp, doc,
            "/*[local-name()='report']/@name | /*[local-name()='REPORT']/@name | /*[local-name()='report']/@Name | /*[local-name()='REPORT']/@Name");
        if (name == null || name.isEmpty()) name = xmlFile.getName();

        int numBloques = (int) evalCount(xp, doc,
            "count(/*[local-name()='report']/*[local-name()='data']/*[local-name()='dataSource'])");

        int numItems = (int) evalCount(xp, doc,
            "count(/*[local-name()='report']/*[local-name()='data']/*[local-name()='dataSource']//*[local-name()='dataItem'])");
		
		int numFieldBody = (int) evalCount(xp, doc,
            "count(//*[local-name()='field'])");

        int numProgramUnits = (int) evalCount(xp, doc,
            "count(//*[local-name()='programUnits']/*[local-name()='function'])");

        int numMaestros = (int) evalCount(xp, doc,
            "count(//*[local-name()='group'][./*[local-name()='group']])");
        int numDetalles = (int) evalCount(xp, doc,
            "count(//*[local-name()='group'][parent::*[local-name()='group']])");

        System.out.println("Reporte: " + name);
        System.out.println("Numero de bloques (dataSource): " + numBloques);
        System.out.println("Numero de items de informacion (dataItem): " + numItems);
		System.out.println("Numero de items visibles (field): " + numFieldBody);
        System.out.println("Program Units (programUnit): " + numProgramUnits);
        System.out.println("Grupos maestro (group con subgrupos): " + numMaestros);
        System.out.println("Grupos detalle (group hijo de group): " + numDetalles);
		
		
		// -------- CLASIFICACIÓN ----------
		
		String categoria;

        if (numBloques <= 2) {
            categoria = "Baja";
        } else if (numBloques <= 4) {
            categoria = "Media";
        } else {
            categoria = "Alta";
        }

        boolean subeAlta = false;
        boolean subeMedia = false;

        if (numFieldBody > 30) {
            subeAlta = true;
        } else if (numFieldBody > 10 && categoria.equals("Baja")) {
            subeMedia = true;
        }

        if (numMaestros > 0 && numDetalles > 0 && categoria.equals("Baja")) {
            subeMedia = true;
        }
		
		if (numProgramUnits > 0 && categoria.equals("Baja")){
			subeMedia = true;
		}

        if (subeAlta) {
            categoria = "Alta";
        } else if (subeMedia && categoria.equals("Baja")) {
            categoria = "Media";
        }

        System.out.println("\nClasificacion segun criterios: " + categoria);
    }
	// ----------- EVALUACIÓN PARA CONTENOS NUMERICOS --------------
    private static double evalCount(XPath xp, Document doc, String expr) throws XPathExpressionException {
        return ((Number) xp.evaluate(expr, doc, XPathConstants.NUMBER)).doubleValue();
    }
	// ----------- EVALUACION PARA TEXTO -------------
    private static String evalString(XPath xp, Document doc, String expr) {
        try {
            String r = (String) xp.evaluate(expr, doc, XPathConstants.STRING);
            return r == null ? "" : r.trim();
        } catch (Exception e) {
            return "";
        }
    }
}
