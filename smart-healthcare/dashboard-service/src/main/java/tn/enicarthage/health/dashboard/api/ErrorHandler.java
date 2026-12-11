package tn.enicarthage.health.dashboard.api;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.graphql.data.method.annotation.GraphQlExceptionHandler;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.web.bind.annotation.ControllerAdvice;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;
import tn.enicarthage.health.dashboard.service.IntrouvableException;

/**
 * Erreurs des requêtes et mutations. Le champ en erreur vaut null, le reste de la réponse est
 * renvoyé normalement.
 */
@ControllerAdvice
public class ErrorHandler {
    private static final Logger journal = LoggerFactory.getLogger(ErrorHandler.class);

    @GraphQlExceptionHandler
    public GraphQLError indisponible(GraphqlErrorBuilder<?> erreur,
                                     ServiceIndisponibleException e) {
        journal.warn("{} : {}", e.getMessage(), String.valueOf(e.getCause()));
        return erreur.errorType(ErrorType.INTERNAL_ERROR)
                .message(e.getMessage())
                .extensions(Map.of("code", "SERVICE_INDISPONIBLE", "service", e.service()))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError invalide(GraphqlErrorBuilder<?> erreur, RequeteInvalideException e) {
        return erreur.errorType(ErrorType.BAD_REQUEST)
                .message(e.getMessage())
                .extensions(Map.of("code", "REQUETE_INVALIDE"))
                .build();
    }

    @GraphQlExceptionHandler
    public GraphQLError introuvable(GraphqlErrorBuilder<?> erreur, IntrouvableException e) {
        return erreur.errorType(ErrorType.NOT_FOUND)
                .message(e.getMessage())
                .extensions(Map.of("code", "INTROUVABLE"))
                .build();
    }
}
