package tn.enicarthage.health.dossier.securite;

import org.apache.cxf.binding.soap.SoapFault;
import org.apache.cxf.binding.soap.SoapMessage;
import org.apache.cxf.phase.AbstractPhaseInterceptor;
import org.apache.cxf.phase.Phase;
import org.apache.cxf.service.model.BindingOperationInfo;
import org.springframework.security.core.context.SecurityContextHolder;
import tn.enicarthage.health.security.Appelant;

/**
 * Intercepteur CXF. Toutes les opérations SOAP partagent la même adresse HTTP : le rôle ne
 * peut être contrôlé qu'après la lecture du message, qui donne le nom de l'opération. Un
 * refus est renvoyé sous forme de SOAP Fault.
 */
public class ControleRoles extends AbstractPhaseInterceptor<SoapMessage> {

    public ControleRoles() {
        super(Phase.PRE_INVOKE);
    }

    @Override
    public void handleMessage(SoapMessage message) {
        BindingOperationInfo operation = message.getExchange().getBindingOperationInfo();
        String nom = operation == null ? null : operation.getName().getLocalPart();
        if (!ReglesDossier.autorise(nom,
                Appelant.roles(SecurityContextHolder.getContext().getAuthentication()))) {
            throw new SoapFault("Accès refusé : votre rôle ne permet pas l'opération " + nom,
                    message.getVersion().getSender());
        }
    }
}
