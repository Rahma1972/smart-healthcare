
import { mkdir, writeFile, copyFile } from "node:fs/promises";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const GATEWAY = (process.env.GATEWAY ?? "http://localhost:8080").replace(/\/$/, "");
const racine = join(dirname(fileURLToPath(import.meta.url)), "..");
const sortie = join(racine, "docs", "contrats");

const contrats = [
  ["/ws/dossier?wsdl", "dossier-soap.wsdl", "SOAP : WSDL"],
  ["/graphql/schema", "tableau-de-bord.graphqls", "GraphQL : SDL"],
  ["/docs/portail", "portail-rest.openapi.json", "REST : OpenAPI du portail"],
  ["/docs/authentification", "authentification.openapi.json", "REST : OpenAPI de l'authentification"],
  ["/docs/orchestration", "orchestration.openapi.json", "REST : OpenAPI de l'orchestration"],
];

await mkdir(sortie, { recursive: true });
let echecs = 0;
for (const [chemin, fichier, libelle] of contrats) {
  try {
    const r = await fetch(GATEWAY + chemin, { signal: AbortSignal.timeout(15_000) });
    if (!r.ok) throw new Error(`statut ${r.status}`);
    let texte = await r.text();
    if (fichier.endsWith(".json")) texte = JSON.stringify(JSON.parse(texte), null, 2) + "\n";
    await writeFile(join(sortie, fichier), texte, "utf8");
    console.log(`OK     ${libelle} -> docs/contrats/${fichier}`);
  } catch (e) {
    echecs++;
    console.log(`ECHEC  ${libelle} (${chemin}) : ${e.cause?.code ?? e.message}`);
  }
}
await copyFile(join(racine, "contracts/src/main/resources/proto/telemetrie.proto"), join(sortie, "telemetrie-grpc.proto"));
console.log("OK     gRPC : .proto -> docs/contrats/telemetrie-grpc.proto");
process.exit(echecs ? 1 : 0);
