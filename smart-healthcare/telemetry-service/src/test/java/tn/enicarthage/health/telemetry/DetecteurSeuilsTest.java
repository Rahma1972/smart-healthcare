package tn.enicarthage.health.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import tn.enicarthage.health.telemetry.domain.Mesure;
import tn.enicarthage.health.telemetry.service.DetecteurSeuils;
import tn.enicarthage.health.telemetry.service.Diagnostic;

/** Vérifie chaque borne du tableau des seuils de l'étape 1. */
class DetecteurSeuilsTest {

    private final DetecteurSeuils detecteur = new DetecteurSeuils();

    @Test
    void frequenceCardiaque() {
        assertThat(gravite(39, null, null)).isEqualTo("CRITIQUE");
        assertThat(gravite(40, null, null)).isEqualTo("MODEREE");
        assertThat(gravite(49, null, null)).isEqualTo("MODEREE");
        assertThat(gravite(50, null, null)).isEqualTo("NORMALE");
        assertThat(gravite(110, null, null)).isEqualTo("NORMALE");
        assertThat(gravite(111, null, null)).isEqualTo("MODEREE");
        assertThat(gravite(130, null, null)).isEqualTo("MODEREE");
        assertThat(gravite(131, null, null)).isEqualTo("CRITIQUE");
        assertThat(gravite(0, null, null)).isEqualTo("CRITIQUE");
    }

    @Test
    void saturationEnOxygene() {
        assertThat(gravite(null, 89, null)).isEqualTo("CRITIQUE");
        assertThat(gravite(null, 90, null)).isEqualTo("MODEREE");
        assertThat(gravite(null, 93, null)).isEqualTo("MODEREE");
        assertThat(gravite(null, 94, null)).isEqualTo("NORMALE");
    }

    @Test
    void frequenceRespiratoire() {
        assertThat(gravite(null, null, 7)).isEqualTo("CRITIQUE");
        assertThat(gravite(null, null, 8)).isEqualTo("MODEREE");
        assertThat(gravite(null, null, 11)).isEqualTo("MODEREE");
        assertThat(gravite(null, null, 12)).isEqualTo("NORMALE");
        assertThat(gravite(null, null, 20)).isEqualTo("NORMALE");
        assertThat(gravite(null, null, 21)).isEqualTo("MODEREE");
        assertThat(gravite(null, null, 29)).isEqualTo("MODEREE");
        assertThat(gravite(null, null, 30)).isEqualTo("CRITIQUE");
    }

    @Test
    void uneChuteEstCritique() {
        Diagnostic diagnostic = detecteur
                .analyser(new Mesure("CAP-0001", "PAT-0001", 75, 98, 15, true, Instant.now()))
                .orElseThrow();
        assertThat(diagnostic.gravite().name()).isEqualTo("CRITIQUE");
        assertThat(diagnostic.motif()).contains("Chute");
    }

    @Test
    void laGraviteLaPlusHauteLEmporteEtLeMotifListeTout() {
        Diagnostic diagnostic = detecteur
                .analyser(new Mesure("CAP-0001", "PAT-0001", 120, 85, 16, false, Instant.now()))
                .orElseThrow();
        assertThat(diagnostic.gravite().name()).isEqualTo("CRITIQUE");
        assertThat(diagnostic.motif()).contains("120 bpm (modérée)", "SpO2 85 % (critique)");
    }

    private String gravite(Integer fc, Integer spo2, Integer fr) {
        return detecteur
                .analyser(new Mesure("CAP-0001", "PAT-0001", fc, spo2, fr, false, Instant.now()))
                .map(d -> d.gravite().name())
                .orElse("NORMALE");
    }
}
