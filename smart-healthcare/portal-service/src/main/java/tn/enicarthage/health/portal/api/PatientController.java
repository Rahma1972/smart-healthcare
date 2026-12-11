package tn.enicarthage.health.portal.api;

import tn.enicarthage.health.portal.api.dto.Liste;
import tn.enicarthage.health.portal.api.dto.ModificationProfil;
import tn.enicarthage.health.portal.api.dto.OrdonnanceDto;
import tn.enicarthage.health.portal.api.dto.ProfilDto;
import tn.enicarthage.health.portal.api.dto.Uris;
import tn.enicarthage.health.portal.service.PatientService;
import tn.enicarthage.health.security.Appelant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = Uris.PATIENTS, produces = {
        MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE})
@Tag(name = "Patients")
public class PatientController {
    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Lire le profil")
    @ApiResponse(responseCode = "200", description = "Profil")
    @ApiResponse(responseCode = "404", description = "Patient inconnu", content = {})
    public ProfilDto lire(@PathVariable("id") String id, Authentication appelant) {
        Appelant.exigerProprietaire(appelant, id);
        return ProfilDto.de(service.lire(id));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Mettre à jour les coordonnées")
    @ApiResponse(responseCode = "200", description = "Profil mis à jour")
    @ApiResponse(responseCode = "400", description = "Donnée incorrecte", content = {})
    @ApiResponse(responseCode = "404", description = "Patient inconnu", content = {})
    public ProfilDto modifier(@PathVariable("id") String id,
                              @Valid @RequestBody ModificationProfil m,
                              Authentication appelant) {
        Appelant.exigerProprietaire(appelant, id);
        return ProfilDto.de(service.modifierCoordonnees(id, m.telephone(), m.email(), m.adresse(),
                m.ville(), m.contactUrgence()));
    }

    @GetMapping("/{id}/ordonnances")
    @Operation(summary = "Historique des ordonnances et prescriptions")
    @ApiResponse(responseCode = "200", description = "Ordonnances, de la plus récente à la plus ancienne")
    @ApiResponse(responseCode = "404", description = "Patient inconnu", content = {})
    public Liste<OrdonnanceDto> ordonnances(@PathVariable("id") String id,
                                            Authentication appelant) {
        Appelant.exigerProprietaire(appelant, id);
        return Liste.de(service.ordonnances(id), OrdonnanceDto::de);
    }
}
