package tn.enicarthage.health.portal.config;

import tn.enicarthage.health.portal.domain.Creneau;
import tn.enicarthage.health.portal.domain.Medecin;
import tn.enicarthage.health.portal.domain.Ordonnance;
import tn.enicarthage.health.portal.domain.Prescription;
import tn.enicarthage.health.portal.domain.ProfilPatient;
import tn.enicarthage.health.portal.repository.CreneauRepository;
import tn.enicarthage.health.portal.repository.MedecinRepository;
import tn.enicarthage.health.portal.repository.OrdonnanceRepository;
import tn.enicarthage.health.portal.repository.ProfilPatientRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Données entièrement fictives. Des créneaux sont recréés quand il n'en reste plus à venir. */
@Configuration
public class DonneesDemo {

    @Bean
    CommandLineRunner initialiser(MedecinRepository medecins, ProfilPatientRepository patients,
                                  CreneauRepository creneaux, OrdonnanceRepository ordonnances,
                                  Clock horloge) {
        return args -> {
            LocalDate aujourdhui = LocalDate.now(horloge);
            if (medecins.count() == 0) {
                Medecin m1 = medecins.save(new Medecin("MED-0001", "Dr Karim Bouazizi", "Cardiologie"));
                Medecin m2 = medecins.save(new Medecin("MED-0002", "Dr Sonia Chaabane", "Médecine générale"));

                ProfilPatient p1 = patients.save(profil("PAT-0001", "Trabelsi", "Amine", "Ariana", "1"));
                ProfilPatient p2 = patients.save(profil("PAT-0002", "Jebali", "Salma", "Tunis", "2"));
                patients.save(profil("PAT-0003", "Mansouri", "Youssef", "La Marsa", "3"));
                ProfilPatient p4 = patients.save(profil("PAT-0004", "Gharbi", "Ines", "Ben Arous", "4"));

                ordonnances.save(new Ordonnance(p1, m1, aujourdhui.minusDays(20), List.of(
                        new Prescription("Antihypertenseur-A 5 mg", "1 comprimé le matin",
                                aujourdhui.plusDays(70)),
                        new Prescription("Antalgique-B 500 mg", "1 comprimé si douleur",
                                aujourdhui.minusDays(10)))));
                ordonnances.save(new Ordonnance(p2, m2, aujourdhui.minusDays(5), List.of(
                        new Prescription("Bronchodilatateur-C", "2 bouffées si gêne",
                                aujourdhui.plusDays(30)))));
                ordonnances.save(new Ordonnance(p4, m2, aujourdhui.minusDays(40), List.of(
                        new Prescription("Antidiabétique-D 850 mg", "1 comprimé matin et soir",
                                aujourdhui.plusDays(50)))));
            }

            LocalDateTime maintenant = LocalDateTime.now(horloge);
            if (creneaux.findByDisponibleTrueAndDebutBetweenOrderByDebut(
                    maintenant, maintenant.plusYears(1)).isEmpty()) {
                // Un créneau déjà présent (même réservé) n'est pas recréé
                creneaux.saveAll(creneauxDemo(medecins.findAll(), maintenant).stream()
                        .filter(c -> creneaux.findByMedecin_IdAndDebutBetween(
                                c.getMedecin().getId(), c.getDebut(), c.getDebut()).isEmpty())
                        .toList());
            }
        };
    }

    /** Deux créneaux proches pour les urgences, puis quatre par jour pendant sept jours. */
    private static List<Creneau> creneauxDemo(List<Medecin> medecins, LocalDateTime maintenant) {
        List<Creneau> liste = new ArrayList<>();
        LocalDateTime prochaineHeure = maintenant.truncatedTo(ChronoUnit.HOURS).plusHours(1);
        LocalDate demain = maintenant.toLocalDate().plusDays(1);
        for (Medecin medecin : medecins) {
            for (int h = 0; h < 2; h++) {
                LocalDateTime debut = prochaineHeure.plusHours(h);
                // Évite tout doublon avec les créneaux des jours suivants
                if (debut.toLocalDate().isBefore(demain)) {
                    liste.add(new Creneau(medecin, debut, 30));
                }
            }
            for (int j = 0; j < 7; j++) {
                for (int heure : new int[] {9, 10, 11, 14}) {
                    liste.add(new Creneau(medecin, demain.plusDays(j).atTime(heure, 0), 30));
                }
            }
        }
        return liste;
    }

    private static ProfilPatient profil(String id, String nom, String prenom, String ville, String n) {
        return new ProfilPatient(id, nom, prenom, "+216 20 000 00" + n,
                "patient" + n + "@example.org", n + " rue de la Démonstration", ville,
                "Proche fictif, +216 50 000 00" + n);
    }
}
