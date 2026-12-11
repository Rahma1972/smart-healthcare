// @vitest-environment node
import { createServer } from "node:http";
import { createRequire } from "node:module";
import { useServer } from "graphql-ws/use/ws";
import { afterAll, beforeAll, describe, expect, it, vi } from "vitest";
import { WebSocketServer } from "ws";

/**
 * Vrai échange du protocole graphql-transport-ws (celui de Spring for GraphQL) : un serveur
 * graphql-ws joue le tableau de bord et vérifie le jeton reçu dans connection_init.
 */
// graphql existe en deux versions (ESM, CommonJS) : le serveur graphql-ws utilise la version CommonJS
const { buildSchema } = createRequire(import.meta.url)("graphql");
const schema = buildSchema(`
  type Query { vide: String }
  type Constante { frequenceCardiaque: Int }
  type Subscription { constantes(patientId: ID!): Constante! }
`);
const roots = {
  subscription: {
    async *constantes({ patientId }) {
      for (const valeur of [150, 151]) yield { constantes: { frequenceCardiaque: valeur + (patientId === "PAT-0002" ? 1000 : 0) } };
    },
  },
};

let http;
let abonner;
let fermerAbonnements;
const jetonsRecus = [];

beforeAll(async () => {
  http = createServer();
  const wss = new WebSocketServer({ server: http, path: "/graphql" });
  useServer(
    {
      schema,
      roots,
      onConnect: (ctx) => {
        jetonsRecus.push(ctx.connectionParams?.Authorization);
        return ctx.connectionParams?.Authorization === "Bearer jeton-valide";
      },
    },
    wss,
  );
  await new Promise((resolve) => http.listen(0, resolve));
  vi.doMock("../config", () => ({ WS_URL: `ws://localhost:${http.address().port}/graphql`, API_URL: "" }));
  vi.stubGlobal("WebSocket", (await import("ws")).WebSocket);
  ({ abonner, fermerAbonnements } = await import("../api/abonnements"));
});

afterAll(async () => {
  fermerAbonnements();
  await new Promise((resolve) => http.close(resolve));
});

describe("abonnements GraphQL par WebSocket", () => {
  it("envoie le jeton dans connection_init et reçoit les messages", async () => {
    const recus = [];
    const fin = new Promise((resolve) => {
      abonner("jeton-valide", "subscription S($patientId: ID!) { constantes(patientId: $patientId) { frequenceCardiaque } }",
        { patientId: "PAT-0001" }, {
          surMessage: (data) => {
            recus.push(data.constantes.frequenceCardiaque);
            if (recus.length === 2) resolve();
          },
        });
    });
    await fin;
    expect(recus).toEqual([150, 151]);
    expect(jetonsRecus).toContain("Bearer jeton-valide");
    fermerAbonnements();
  });

  it("signale un jeton refusé par le serveur", async () => {
    const erreur = await new Promise((resolve) => {
      abonner("jeton-faux", "subscription { constantes(patientId: \"PAT-0001\") { frequenceCardiaque } }", {}, {
        surMessage: () => resolve(null),
        surErreur: resolve,
      });
    });
    expect(erreur).toContain("Connexion temps réel");
    expect(jetonsRecus).toContain("Bearer jeton-faux");
  });
});
