package tn.enicarthage.health.dossier.config;

import tn.enicarthage.health.dossier.domain.Couverture;
import tn.enicarthage.health.dossier.domain.LettreCle;
import tn.enicarthage.health.dossier.domain.Patient;
import tn.enicarthage.health.dossier.domain.PriseEnCharge;
import tn.enicarthage.health.dossier.repository.CouvertureRepository;
import tn.enicarthage.health.dossier.repository.PatientRepository;
import tn.enicarthage.health.dossier.service.ActeSaisi;
import tn.enicarthage.health.dossier.service.DossierMetier;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Données entièrement fictives, créées au premier démarrage. */
@Configuration
public class DonneesDemo {

    @Bean
    CommandLineRunner initialiser(PatientRepository patients, CouvertureRepository couvertures,
                                  DossierMetier metier) {
        return args -> {
            if (patients.count() > 0) {
                return;
            }
            LocalDate debut = LocalDate.of(2026, 1, 1);
            LocalDate fin = LocalDate.of(2027, 12, 31);

            Patient p1 = patients.save(new Patient("PAT-0001", "Trabelsi", "Amine",
                    LocalDate.of(1958, 3, 14), "CNAM-00000001", "VIG-000001", "O+",
                    List.of("Pénicilline"), List.of("Hypertension")));
            Patient p2 = patients.save(new Patient("PAT-0002", "Jebali", "Salma",
                    LocalDate.of(1972, 7, 2), "CNAM-00000002", "VIG-000002", "A+",
                    List.of(), List.of("Asthme")));
            Patient p3 = patients.save(new Patient("PAT-0003", "Mansouri", "Youssef",
                    LocalDate.of(1990, 11, 23), "CNAM-00000003", "VIG-000003", "B-",
                    List.of(), List.of()));
            Patient p4 = patients.save(new Patient("PAT-0004", "Gharbi", "Ines",
                    LocalDate.of(1965, 1, 9), "CNAM-00000004", "VIG-000004", "AB+",
                    List.of("Iode"), List.of("Diabète de type 2")));

            couvertures.save(new Couverture(p1, PriseEnCharge.PUBLIQUE, debut, fin));
            couvertures.save(new Couverture(p2, PriseEnCharge.PRIVEE, debut, fin));
            couvertures.save(new Couverture(p3, PriseEnCharge.REMBOURSEMENT, debut, fin));
            // Couverture expirée : cas « à régulariser »
            couvertures.save(new Couverture(p4, PriseEnCharge.PUBLIQUE,
                    LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)));

            metier.emettreFeuille("PAT-0001", "MED-0001", LocalDate.of(2026, 9, 15),
                    List.of(new ActeSaisi("CONS-CARD", LettreCle.CS, 1),
                            new ActeSaisi("ECG", LettreCle.K, 12)));
        };
    }
}
