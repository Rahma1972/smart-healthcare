package tn.enicarthage.health.orchestrator.client.soap;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import java.util.ArrayList;
import java.util.List;

/** Type XML dossierPatient du WSDL. Tous les éléments sont déclarés, même non utilisés. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "dossierPatient", propOrder = {"patientId", "nom", "prenom", "dateNaissance",
        "matriculeCnam", "codeVignette", "groupeSanguin", "allergies", "antecedents"})
public class DossierXml {
    public String patientId;
    public String nom;
    public String prenom;
    public String dateNaissance;
    public String matriculeCnam;
    public String codeVignette;
    public String groupeSanguin;
    @XmlElement(name = "allergie")
    public List<String> allergies = new ArrayList<>();
    @XmlElement(name = "antecedent")
    public List<String> antecedents = new ArrayList<>();
}
