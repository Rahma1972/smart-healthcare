package tn.enicarthage.health.portal.api;

import tn.enicarthage.health.portal.api.dto.Liste;
import tn.enicarthage.health.portal.api.dto.ModificationRendezVous;
import tn.enicarthage.health.portal.api.dto.NouveauRendezVous;
import tn.enicarthage.health.portal.api.dto.RendezVousDto;
import tn.enicarthage.health.portal.api.dto.Uris;
import tn.enicarthage.health.portal.domain.RendezVous;
import tn.enicarthage.health.portal.service.RendezVousService;
import tn.enicarthage.health.portal.service.Resultat;
import tn.enicarthage.health.security.Appelant;
import tn.enicarthage.health.security.Roles;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = Uris.RENDEZ_VOUS, produces = {
        MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Rendez-vous")
public class RendezVousController {
    private final RendezVousService service;

    public RendezVousController(RendezVousService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les rendez-vous d'un patient")
    public Liste<RendezVousDto> lister(@RequestParam("patientId") String patientId,
                                       Authentication appelant) {
        Appelant.exigerProprietaire(appelant, patientId);
        return Liste.de(service.lister(patientId), RendezVousDto::de);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire un rendez-vous")
    @ApiResponse(responseCode = "200", description = "Rendez-vous")
    @ApiResponse(responseCode = "404", description = "Rendez-vous inconnu", content = {})
    public RendezVousDto lire(@PathVariable("id") Long id, Authentication appelant) {
        return RendezVousDto.de(duPatient(id, appelant));
    }

    @PostMapping
    @Operation(summary = "Réserver un rendez-vous, y compris en urgence")
    @ApiResponse(responseCode = "201", description = "Rendez-vous créé")
    @ApiResponse(responseCode = "200", description = "Déjà réservé pour cette alerte")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "409", description = "Créneau indisponible", content = {})
    public ResponseEntity<RendezVousDto> reserver(@Valid @RequestBody NouveauRendezVous demande,
                                                  Authentication appelant) {
        controlerReservation(demande, appelant);
        Resultat<RendezVous> resultat = service.reserver(demande.patientId(), demande.creneauId(),
                demande.motif(), demande.alerteId());
        RendezVousDto dto = RendezVousDto.de(resultat.ressource());
        if (!resultat.cree()) {
            return ResponseEntity.ok(dto);
        }
        return ResponseEntity.created(URI.create(dto.liens().self())).body(dto);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un rendez-vous")
    @ApiResponse(responseCode = "200", description = "Rendez-vous modifié")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "404", description = "Rendez-vous inconnu", content = {})
    @ApiResponse(responseCode = "409", description = "Créneau indisponible", content = {})
    public RendezVousDto modifier(@PathVariable("id") Long id,
                                  @Valid @RequestBody ModificationRendezVous demande,
                                  Authentication appelant) {
        duPatient(id, appelant);
        return RendezVousDto.de(service.modifier(id, demande.creneauId(), demande.motif()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Annuler un rendez-vous")
    @ApiResponse(responseCode = "204", description = "Annulé")
    @ApiResponse(responseCode = "404", description = "Rendez-vous inconnu", content = {})
    public ResponseEntity<Void> annuler(@PathVariable("id") Long id, Authentication appelant) {
        duPatient(id, appelant);
        service.annuler(id);
        return ResponseEntity.noContent().build();
    }

    /** Le rendez-vous, après vérification qu'il appartient bien au patient qui le demande. */
    private RendezVous duPatient(Long id, Authentication appelant) {
        RendezVous rdv = service.lire(id);
        Appelant.exigerProprietaire(appelant, rdv.getPatient().getId());
        return rdv;
    }

    /**
     * Le processus (rôle SERVICE) réserve seulement en urgence, pour une alerte ; un patient
     * réserve pour lui-même, sans identifiant d'alerte.
     */
    private static void controlerReservation(NouveauRendezVous demande, Authentication appelant) {
        if (Appelant.aLeRole(appelant, Roles.SERVICE)) {
            if (demande.alerteId() == null) {
                throw new AccessDeniedException("Un service ne réserve qu'en urgence");
            }
            return;
        }
        Appelant.exigerProprietaire(appelant, demande.patientId());
        if (demande.alerteId() != null) {
            throw new AccessDeniedException("La réservation d'urgence est réservée au processus");
        }
    }
}
