package tn.enicarthage.health.orchestrator.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.enicarthage.health.orchestrator.repository.InstanceRepository;

/**
 * Le processus est lui-même accessible comme un service (chapitre 2). Lecture seule : seules
 * les alertes de la télémétrie démarrent ou font avancer une instance.
 */
@RestController
@RequestMapping(value = "/api/orchestration/processus",
        produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Processus de prise en charge")
public class ProcessusController {
    private final InstanceRepository instances;

    public ProcessusController(InstanceRepository instances) {
        this.instances = instances;
    }

    @GetMapping
    @Operation(summary = "Lister les cent instances les plus récentes")
    public List<ProcessusDto> lister() {
        return instances.findTop100ByOrderByRecueLeDesc().stream()
                .map(ProcessusDto::de)
                .toList();
    }

    @GetMapping("/{alerteId}")
    @Operation(summary = "Suivre le processus d'une alerte")
    @ApiResponse(responseCode = "200", description = "Instance")
    @ApiResponse(responseCode = "404", description = "Alerte inconnue", content = {})
    public ResponseEntity<ProcessusDto> lire(@PathVariable("alerteId") String alerteId) {
        return ResponseEntity.of(instances.findById(alerteId).map(ProcessusDto::de));
    }
}
