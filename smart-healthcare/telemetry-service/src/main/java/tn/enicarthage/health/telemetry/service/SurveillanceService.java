package tn.enicarthage.health.telemetry.service;

import tn.enicarthage.health.telemetry.domain.Alerte;
import tn.enicarthage.health.telemetry.domain.Mesure;
import tn.enicarthage.health.telemetry.repository.AlerteRepository;
import tn.enicarthage.health.telemetry.repository.MesureRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

/**
 * Cœur de la centrale de surveillance, indépendant de gRPC.
 * Chaque écriture est validée immédiatement par le repository : une alerte est donc
 * enregistrée avant d'être diffusée.
 */
@Service
public class SurveillanceService {
    private static final Logger journal = LoggerFactory.getLogger(SurveillanceService.class);
    private static final int LIMITE_PAR_DEFAUT = 20;
    private static final int LIMITE_MAXIMALE = 100;

    private final MesureRepository mesures;
    private final AlerteRepository alertes;
    private final DetecteurSeuils detecteur;
    private final Clock horloge;
    private final Duration silence;
    private final Duration ageMaximalHorsLigne;

    private final Diffuseur<Alerte> fluxAlertes = new Diffuseur<>();
    private final Diffuseur<Mesure> fluxMesures = new Diffuseur<>();

    public SurveillanceService(MesureRepository mesures, AlerteRepository alertes,
            DetecteurSeuils detecteur, Clock horloge,
            @Value("${telemetrie.alerte.silence}") Duration silence,
            @Value("${telemetrie.alerte.age-maximal-hors-ligne}") Duration ageMaximalHorsLigne) {
        this.mesures = mesures;
        this.alertes = alertes;
        this.detecteur = detecteur;
        this.horloge = horloge;
        this.silence = silence;
        this.ageMaximalHorsLigne = ageMaximalHorsLigne;
    }

    /** Mesure reçue en direct : enregistrée, diffusée, puis analysée. */
    public Traitement traiterEnDirect(Mesure mesure) {
        verifier(mesure);
        Enregistrement enregistrement = enregistrer(mesure);
        if (enregistrement.nouvelle()) {
            fluxMesures.publier(enregistrement.mesure());
        }
        Optional<Diagnostic> diagnostic = detecteur.analyser(enregistrement.mesure());
        return diagnostic
                .map(d -> new Traitement(true, signaler(enregistrement.mesure(), d)))
                .orElseGet(() -> new Traitement(false, null));
    }

    /**
     * Mesure stockée hors ligne puis envoyée plus tard. Un renvoi ne crée pas de doublon,
     * et seule une anomalie récente déclenche une alerte.
     */
    public Traitement synchroniser(Mesure mesure) {
        verifier(mesure);
        Enregistrement enregistrement = enregistrer(mesure);
        Optional<Diagnostic> diagnostic = detecteur.analyser(enregistrement.mesure());
        if (diagnostic.isEmpty()) {
            return new Traitement(false, null);
        }
        Instant limite = horloge.instant().minus(ageMaximalHorsLigne);
        if (!enregistrement.nouvelle() || mesure.getHorodatage().isBefore(limite)) {
            return new Traitement(true, null);
        }
        return new Traitement(true, signaler(enregistrement.mesure(), diagnostic.get()));
    }

    /** Envoie les alertes à l'abonné, avec d'abord celles qui n'ont pas été acquittées. */
    public void abonnerAlertes(Abonne<Alerte> abonne, boolean rejouerNonAcquittees) {
        fluxAlertes.abonner(abonne, () -> rejouerNonAcquittees
                ? alertes.findByAcquitteeFalseOrderByCreeeLeAsc()
                : List.of());
    }

    public void desabonnerAlertes(Abonne<Alerte> abonne) {
        fluxAlertes.retirer(abonne);
    }

    public void abonnerMesures(Abonne<Mesure> abonne) {
        fluxMesures.abonner(abonne, List::of);
    }

    public void desabonnerMesures(Abonne<Mesure> abonne) {
        fluxMesures.retirer(abonne);
    }

    /** Acquitter deux fois est sans effet. Renvoie faux si l'alerte n'existe pas. */
    public synchronized boolean acquitter(String alerteId) {
        Optional<Alerte> alerte = alertes.findById(alerteId);
        alerte.filter(a -> !a.isAcquittee()).ifPresent(a -> {
            a.acquitter(horloge.instant());
            alertes.save(a);
        });
        return alerte.isPresent();
    }

    public Optional<Mesure> derniereMesure(String patientId) {
        return mesures.findFirstByPatientIdOrderByHorodatageDesc(patientId);
    }

    /** Alertes les plus récentes, d'un patient ou de tous si l'identifiant est vide. */
    public List<Alerte> alertesRecentes(String patientId, int limite) {
        Limit nombre = Limit.of(limite <= 0 ? LIMITE_PAR_DEFAUT : Math.min(limite, LIMITE_MAXIMALE));
        return patientId.isBlank()
                ? alertes.findByOrderByCreeeLeDesc(nombre)
                : alertes.findByPatientIdOrderByCreeeLeDesc(patientId, nombre);
    }

    public void fermerFlux() {
        fluxAlertes.fermer();
        fluxMesures.fermer();
    }

    public int nombreAbonnesAlertes() { return fluxAlertes.nombreAbonnes(); }

    public int nombreAbonnesMesures() { return fluxMesures.nombreAbonnes(); }

    /**
     * Règle anti-répétition : une alerte du patient est réutilisée si elle a reçu une anomalie
     * pendant le délai de silence, si sa gravité est au moins égale et si elle couvre les mêmes
     * natures d'anomalie. Sinon une alerte est créée (première anomalie, aggravation, nouvelle
     * nature, par exemple une chute, ou nouvel épisode).
     */
    private synchronized String signaler(Mesure mesure, Diagnostic diagnostic) {
        Instant maintenant = horloge.instant();
        Optional<Alerte> ouverte = alertes
                .findByPatientIdAndDerniereAnomalieAfter(mesure.getPatientId(), maintenant.minus(silence))
                .stream()
                .filter(a -> a.getGravite().compareTo(diagnostic.gravite()) >= 0)
                .filter(a -> a.couvre(diagnostic.types()))
                .max(Comparator.comparing(Alerte::getGravite).thenComparing(Alerte::getCreeeLe));
        if (ouverte.isPresent()) {
            Alerte alerte = ouverte.get();
            // Une anomalie moins grave ne prolonge pas une alerte plus grave
            if (alerte.getGravite() == diagnostic.gravite()) {
                alerte.signalerAnomalie(maintenant);
                alertes.save(alerte);
            }
            return alerte.getId();
        }
        Alerte alerte = new Alerte(mesure.getPatientId(), diagnostic.gravite(),
                diagnostic.types(), diagnostic.motif(), mesure, maintenant);
        // L'objet d'origine est conservé : sa mesure est déjà chargée pour la diffusion
        alertes.save(alerte);
        journal.warn("ALERTE {} patient {} : {}", alerte.getGravite(), alerte.getPatientId(),
                alerte.getMotif());
        fluxAlertes.publier(alerte);
        return alerte.getId();
    }

    private synchronized Enregistrement enregistrer(Mesure mesure) {
        Optional<Mesure> existante =
                mesures.findByCapteurIdAndHorodatage(mesure.getCapteurId(), mesure.getHorodatage());
        return existante
                .map(m -> new Enregistrement(m, false))
                .orElseGet(() -> new Enregistrement(mesures.save(mesure), true));
    }

    private static void verifier(Mesure m) {
        if (m.getFrequenceCardiaque() == null && m.getSpo2() == null
                && m.getFrequenceRespiratoire() == null && !m.isChute()) {
            throw new MesureInvalideException("La mesure ne contient aucune valeur");
        }
        borner("frequence_cardiaque", m.getFrequenceCardiaque(), 300);
        borner("spo2", m.getSpo2(), 100);
        borner("frequence_respiratoire", m.getFrequenceRespiratoire(), 100);
    }

    private static void borner(String champ, Integer valeur, int maximum) {
        if (valeur != null && (valeur < 0 || valeur > maximum)) {
            throw new MesureInvalideException(
                    champ + " doit être compris entre 0 et " + maximum + " (reçu " + valeur + ")");
        }
    }

    private record Enregistrement(Mesure mesure, boolean nouvelle) { }
}
