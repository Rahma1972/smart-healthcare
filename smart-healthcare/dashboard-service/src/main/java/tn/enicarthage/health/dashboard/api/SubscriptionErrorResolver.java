package tn.enicarthage.health.dashboard.api;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.execution.SubscriptionExceptionResolverAdapter;
import org.springframework.stereotype.Component;
import tn.enicarthage.health.dashboard.client.ServiceIndisponibleException;
import tn.enicarthage.health.dashboard.domain.RequeteInvalideException;

/** Erreurs qui interrompent un abonnement : le client reçoit un message exploitable. */
@Component
public class SubscriptionErrorResolver extends SubscriptionExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable erreur) {
        if (erreur instanceof ServiceIndisponibleException) {
            return erreur(ErrorType.INTERNAL_ERROR, erreur.getMessage());
        }
        if (erreur instanceof RequeteInvalideException) {
            return erreur(ErrorType.BAD_REQUEST, erreur.getMessage());
        }
        return null;
    }

    private static GraphQLError erreur(ErrorType type, String message) {
        return GraphqlErrorBuilder.newError().errorType(type).message(message).build();
    }
}
