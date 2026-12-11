package tn.enicarthage.health.dossier.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.io.StringWriter;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.SAXException;

/** Construit la feuille de soins en XML et la valide avec le XSD du module contracts. */
public final class FeuilleXml {
    public static final String NS = "http://healthcare.enicarthage.tn/feuille/v1";
    private static final String XSD = "/xsd/feuille-de-soins.xsd";

    private FeuilleXml() { }

    public static String generer(ContenuFeuille f) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            Document doc = factory.newDocumentBuilder().newDocument();

            Element racine = doc.createElementNS(NS, "feuilleDeSoins");
            racine.setAttribute("numero", f.numero());
            doc.appendChild(racine);

            texte(racine, "patientId", f.patientId());
            texte(racine, "matriculeCnam", f.matriculeCnam());
            texte(racine, "codeVignette", f.codeVignette());
            texte(racine, "medecinId", f.medecinId());
            texte(racine, "dateSoin", f.dateSoin().toString());
            if (f.priseEnCharge() != null) {
                texte(racine, "priseEnCharge", f.priseEnCharge().name());
            }

            Element actes = enfant(racine, "actes");
            for (LigneActe l : f.lignes()) {
                Element acte = enfant(actes, "acte");
                texte(acte, "code", l.acte().code());
                texte(acte, "lettreCle", l.acte().lettreCle().name());
                texte(acte, "coefficient", String.valueOf(l.coefficient()));
                if (l.taux() != null) {
                    texte(acte, "tauxRemboursement", String.valueOf(l.taux()));
                }
                texte(acte, "montant", l.montant().toPlainString());
                texte(acte, "partCnam", l.partCnam().toPlainString());
            }

            Element totaux = enfant(racine, "totaux");
            texte(totaux, "montantTotal", f.totaux().montantTotal().toPlainString());
            texte(totaux, "partCnam", f.totaux().partCnam().toPlainString());
            texte(totaux, "resteACharge", f.totaux().resteACharge().toPlainString());

            StringWriter sortie = new StringWriter();
            TransformerFactory.newInstance().newTransformer()
                    .transform(new DOMSource(doc), new StreamResult(sortie));
            return sortie.toString();
        } catch (ParserConfigurationException | TransformerException e) {
            throw new IllegalStateException("Génération de la feuille de soins impossible", e);
        }
    }

    /** Lève une exception si le document ne respecte pas le schéma. */
    public static void valider(String xml) {
        try (InputStream xsd = FeuilleXml.class.getResourceAsStream(XSD)) {
            if (xsd == null) {
                throw new IllegalStateException("Schéma introuvable : " + XSD);
            }
            SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
                    .newSchema(new StreamSource(xsd))
                    .newValidator()
                    .validate(new StreamSource(new StringReader(xml)));
        } catch (SAXException | IOException e) {
            throw new IllegalStateException("Feuille de soins non conforme : " + e.getMessage(), e);
        }
    }

    private static Element enfant(Element parent, String nom) {
        Element e = parent.getOwnerDocument().createElementNS(NS, nom);
        parent.appendChild(e);
        return e;
    }

    private static void texte(Element parent, String nom, String valeur) {
        enfant(parent, nom).setTextContent(valeur);
    }
}
