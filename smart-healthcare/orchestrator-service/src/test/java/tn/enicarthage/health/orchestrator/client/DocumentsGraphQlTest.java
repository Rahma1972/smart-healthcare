package tn.enicarthage.health.orchestrator.client;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.ExecutionInput;
import graphql.ParseAndValidate;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.SchemaParser;
import graphql.schema.idl.UnExecutableSchemaGenerator;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Les documents envoyés par l'orchestrateur respectent le contrat du tableau de bord. */
class DocumentsGraphQlTest {

    @Test
    void lesDocumentsSontValidesPourLeSchema() throws Exception {
        GraphQLSchema schema;
        try (Reader contrat = new InputStreamReader(
                getClass().getResourceAsStream("/graphql/schema.graphqls"),
                StandardCharsets.UTF_8)) {
            schema = UnExecutableSchemaGenerator.makeUnExecutableSchema(
                    new SchemaParser().parse(contrat));
        }

        for (String document : new String[] {TableauDeBordGraphQlClient.INTERVENTIONS,
                TableauDeBordGraphQlClient.ENREGISTRER}) {
            assertThat(ParseAndValidate.parseAndValidate(schema,
                    ExecutionInput.newExecutionInput(document).build()).getErrors()).isEmpty();
        }
    }
}
