package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.ActeCatalogue;
import tn.enicarthage.health.dossier.domain.ActeMedical;
import tn.enicarthage.health.dossier.domain.Couverture;
import tn.enicarthage.health.dossier.domain.FeuilleDeSoins;
import tn.enicarthage.health.dossier.domain.Patient;
import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import tn.enicarthage.health.dossier.repository.ActeMedicalRepository;
import tn.enicarthage.health.dossier.repository.CouvertureRepository;
import tn.enicarthage.health.dossier.repository.FeuilleDeSoinsRepository;
import tn.enicarthage.health.dossier.repository.PatientRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DossierMetier {
    private static final Pattern PATIENT_ID = Pattern.compile("PAT-[0-9]{4}");
    private static final Pattern MEDECIN_ID = Pattern.compile("MED-[0-9]{4}");

    private final PatientRepository patients;
    private final CouvertureRepository couvertures;
    private final FeuilleDeSoinsRepository feuilles;
    private final ActeMedicalRepository actes;

    public DossierMetier(PatientRepository patients, CouvertureRepository couvertures,
                         FeuilleDeSoinsRepository feuilles, ActeMedicalRepository actes) {
        this.patients = patients;
        this.couvertures = couvertures;
        this.feuilles = feuilles;
        this.actes = actes;
    }

    public Patient consulterDossier(String patientId) {
        if (patientId == null || !PATIENT_ID.matcher(patientId).matches()) {
            throw new RequeteInvalideException("Identifiant patient attendu au format PAT-0000");
        }
        return patients.findById(patientId)
                .orElseThrow(() -> new PatientInconnuException(patientId));
    }

    public Droits verifierDroits(String patientId, String codeActe, LocalDate dateSoin) {
        consulterDossier(patientId);
        ActeCatalogue acte = acte(codeActe);
        exiger(dateSoin != null, "La date du soin est obligatoire");
        return couvertureActive(patientId, dateSoin)
                .map(c -> new Droits(true,
                        BaremeRemboursement.taux(c.getPriseEnCharge(), acte.categorie()),
                        "Droits ouverts, prise en charge " + c.getPriseEnCharge()))
                .orElseGet(() -> new Droits(false, null,
                        "Aucune couverture active à la date du soin"));
    }

    @Transactional
    public FeuilleDeSoins emettreFeuille(String patientId, String medecinId, LocalDate dateSoin,
                                         List<ActeSaisi> saisis) {
        Patient patient = consulterDossier(patientId);
        exiger(medecinId != null && MEDECIN_ID.matcher(medecinId).matches(),
                "Identifiant médecin attendu au format MED-0000");
        exiger(dateSoin != null && !dateSoin.isAfter(LocalDate.now()),
                "La date du soin est obligatoire et ne peut pas être future");
        exiger(saisis != null && !saisis.isEmpty(), "Au moins un acte est requis");

        // Sans droits ouverts, la feuille est émise avec une part CNAM nulle
        PriseEnCharge priseEnCharge = couvertureActive(patientId, dateSoin)
                .map(Couverture::getPriseEnCharge).orElse(null);

        List<LigneActe> lignes = new ArrayList<>();
        for (ActeSaisi saisi : saisis) {
            ActeCatalogue acte = acte(saisi.code());
            exiger(acte.lettreCle() == saisi.lettreCle(),
                    "L'acte " + acte.code() + " se cote en " + acte.lettreCle());
            exiger(saisi.coefficient() >= 1 && saisi.coefficient() <= 500,
                    "Le coefficient doit être compris entre 1 et 500");
            lignes.add(CalculFeuille.calculer(acte, saisi.coefficient(), priseEnCharge));
        }
        Totaux totaux = CalculFeuille.totaliser(lignes);

        FeuilleDeSoins feuille = feuilles.save(new FeuilleDeSoins(patient, medecinId, dateSoin,
                totaux.montantTotal(), totaux.partCnam(), totaux.resteACharge()));
        String numero = String.format("FS-%d-%06d", dateSoin.getYear(), feuille.getId());
        String xml = FeuilleXml.generer(new ContenuFeuille(numero, patient.getId(),
                patient.getMatriculeCnam(), patient.getCodeVignette(), medecinId, dateSoin,
                priseEnCharge, lignes, totaux));
        FeuilleXml.valider(xml);
        feuille.certifier(numero, xml, Empreinte.sha256(xml));

        for (LigneActe l : lignes) {
            actes.save(new ActeMedical(patient, feuille, l.acte(), l.coefficient(), l.montant(), dateSoin));
        }
        return feuille;
    }

    public List<ActeMedical> consulterHistorique(String patientId, LocalDate debut, LocalDate fin) {
        consulterDossier(patientId);
        LocalDate du = debut != null ? debut : LocalDate.of(1900, 1, 1);
        LocalDate au = fin != null ? fin : LocalDate.of(9999, 12, 31);
        exiger(!du.isAfter(au), "La date de début doit précéder la date de fin");
        return actes.findByPatient_IdAndDateSoinBetweenOrderByDateSoinDesc(patientId, du, au);
    }

    public Comparaison comparerGaranties(String patientId, String codeActe,
                                         PriseEnCharge a, PriseEnCharge b) {
        consulterDossier(patientId);
        ActeCatalogue acte = acte(codeActe);
        exiger(a != null && b != null, "Les deux prises en charge sont obligatoires");
        return new Comparaison(
                CalculFeuille.calculer(acte, acte.coefficient(), a), a,
                CalculFeuille.calculer(acte, acte.coefficient(), b), b);
    }

    private Optional<Couverture> couvertureActive(String patientId, LocalDate date) {
        return couvertures.findByPatient_Id(patientId).stream()
                .filter(c -> c.couvre(date))
                .findFirst();
    }

    private ActeCatalogue acte(String code) {
        return ActeCatalogue.parCode(code)
                .orElseThrow(() -> new RequeteInvalideException("Code d'acte inconnu : " + code));
    }

    private static void exiger(boolean condition, String message) {
        if (!condition) {
            throw new RequeteInvalideException(message);
        }
    }
}
