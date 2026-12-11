package tn.enicarthage.health.security;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.apache.cxf.message.Message;
import org.apache.cxf.phase.AbstractPhaseInterceptor;
import org.apache.cxf.phase.Phase;

/** Ajoute « Authorization: Bearer » à l'en-tête HTTP des appels SOAP (intercepteur CXF). */
public class JetonSoap extends AbstractPhaseInterceptor<Message> {
    private final JetonService jetons;

    public JetonSoap(JetonService jetons) {
        super(Phase.PRE_PROTOCOL);
        this.jetons = jetons;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void handleMessage(Message message) {
        Map<String, List<String>> entetes = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        Map<String, List<String>> existants =
                (Map<String, List<String>>) message.get(Message.PROTOCOL_HEADERS);
        if (existants != null) {
            entetes.putAll(existants);
        }
        entetes.put("Authorization", List.of("Bearer " + jetons.valeur()));
        message.put(Message.PROTOCOL_HEADERS, entetes);
    }
}
