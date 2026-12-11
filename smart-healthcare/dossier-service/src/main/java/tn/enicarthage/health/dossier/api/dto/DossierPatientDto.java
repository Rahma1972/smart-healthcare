package tn.enicarthage.health.dossier.api.dto;

import tn.enicarthage.health.dossier.domain.Patient;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlSchemaType;
import jakarta.xml.bind.annotation.XmlType;
import jakarta.xml.bind.annotation.adapters.XmlJavaTypeAdapter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "dossierPatient", propOrder = {"patientId", "nom", "prenom", "dateNaissance",
        "matriculeCnam", "codeVignette", "groupeSanguin", "allergies", "antecedents"})
public class DossierPatientDto {
    @XmlElement(required = true) private String patientId;
    @XmlElement(required = true) private String nom;
    @XmlElement(required = true) private String prenom;
    @XmlSchemaType(name = "date")
    @XmlJavaTypeAdapter(LocalDateAdapter.class)
    private LocalDate dateNaissance;
    @XmlElement(required = true) private String matriculeCnam;
    @XmlElement(required = true) private String codeVignette;
    private String groupeSanguin;
    @XmlElement(name = "allergie") private List<String> allergies = new ArrayList<>();
    @XmlElement(name = "antecedent") private List<String> antecedents = new ArrayList<>();

    public static DossierPatientDto de(Patient p) {
        DossierPatientDto d = new DossierPatientDto();
        d.patientId = p.getId();
        d.nom = p.getNom();
        d.prenom = p.getPrenom();
        d.dateNaissance = p.getDateNaissance();
        d.matriculeCnam = p.getMatriculeCnam();
        d.codeVignette = p.getCodeVignette();
        d.groupeSanguin = p.getGroupeSanguin();
        d.allergies.addAll(p.getAllergies());
        d.antecedents.addAll(p.getAntecedents());
        return d;
    }
}
