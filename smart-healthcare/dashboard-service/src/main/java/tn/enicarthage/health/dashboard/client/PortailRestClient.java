package tn.enicarthage.health.dashboard.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tn.enicarthage.health.dashboard.domain.Coordonnees;
import tn.enicarthage.health.dashboard.domain.Prescription;

/** Client REST du portail : GET sur les ressources du patient, représentation JSON. */
public class PortailRestClient implements PortailClient {
    private final RestClient http;

    public PortailRestClient(RestClient http) {
        this.http = http;
    }

    @Override
    public Optional<Coordonnees> coordonnees(String patientId) {
        return lire("/api/portal/patients/{id}", patientId, Profil.class)
                .map(p -> new Coordonnees(p.telephone(), p.adresse(), p.ville(),
                        p.contactUrgence()));
    }

    @Override
    public List<Prescription> prescriptions(String patientId) {
        return lire("/api/portal/patients/{id}/ordonnances", patientId, Ordonnances.class)
                .map(liste -> liste.elements().stream()
                        .flatMap(o -> o.prescriptions().stream())
                        .map(p -> new Prescription(p.id(), p.medicament(), p.posologie(),
                                p.dateFin()))
                        .toList())
                .orElse(List.of());
    }

    private <T> Optional<T> lire(String chemin, String patientId, Class<T> type) {
        try {
            T corps = http.get()
                    .uri(chemin, patientId)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(type);
            return Optional.ofNullable(corps);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServiceIndisponibleException("portail", e);
        }
    }

    // Seuls les champs utiles sont lus ; les autres (liens...) sont ignorés
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Profil(String telephone, String adresse, String ville, String contactUrgence) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ordonnances(List<Ordonnance> elements) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ordonnance(List<Ligne> prescriptions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ligne(String id, String medicament, String posologie, LocalDate dateFin) {
    }
}
