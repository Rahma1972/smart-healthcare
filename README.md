# Smart Healthcare — plateforme d'hôpital connecté

Projet Service Oriented Computing, 3e année GINF, 2026-2027.
État actuel : **étapes 3 à 10** : service SOAP `dossier-service`, service REST `portal-service`,
service gRPC `telemetry-service`, capteur virtuel `sensor-simulator`, service GraphQL
`dashboard-service`, orchestrateur `orchestrator-service`, service d'authentification
`auth-service`, API Gateway `gateway` client web React `web-client`, puis (étape 10) scénario de bout en bout et documentation finale.

**Depuis l'étape 8, tous les appels exigent un jeton : commencer par la section 14. Le client web (étape 9) est décrit en section 15, les tests de bout en bout et la documentation (étape 10) en section 16.**

> Toutes les données (patients, matricules, tarifs, taux) sont **fictives**.

## 1. Organisation

```
smart-healthcare/
├── pom.xml                      projet Maven parent
├── docker-compose.yml
├── contracts/                   contrats partagés, aucun code métier
│   └── src/main/resources/      xsd/  proto/  graphql/
├── contracts-grpc/              code Java généré depuis le .proto (section 11)
├── security-commons/            rôles et jetons, partagés par les services
├── gateway/                     API Gateway, port 8080 (section 14)
├── auth-service/                connexion et jetons, port 8081 (section 14)
├── portal-service/              service REST, port 8083 (voir section 10)
├── telemetry-service/           service gRPC, port 9090 (voir section 11)
├── sensor-simulator/            capteur virtuel et console d'alertes
├── dashboard-service/           service GraphQL, port 8084 (voir section 12)
├── orchestrator-service/        processus métier, port 8085 (voir section 13)
├── web-client/                  client web React, port 3000 (section 15)
├── e2e/                         scénario de bout en bout (section 16)
├── docs/                        export des contrats, rapport (section 16)
└── dossier-service/             service SOAP, port 8082
    ├── Dockerfile
    └── src/
        ├── main/java/.../dossier/
        │   ├── api/             web service, types XML (dto), SOAP Fault
        │   ├── service/         règles métier, calculs, XML certifié
        │   ├── repository/      accès aux données (Spring Data JPA)
        │   ├── domain/          entités et énumérations
        │   └── config/          publication CXF, données de démonstration
        └── test/                tests JUnit et requêtes SOAP
```

Les dépendances vont dans un seul sens : `api → service → repository → domain`.

## 2. Prérequis

| Outil | Usage |
|---|---|
| JDK 17 ou plus | compiler et exécuter |
| Maven 3.9 ou plus, avec accès Internet au premier lancement | dépendances |
| SoapUI | tester le service |
| Docker (facultatif à cette étape) | conteneur |

Vérification : `java -version` puis `mvn -version`.

## 3. Compiler, tester, démarrer

Depuis le dossier `smart-healthcare` :

```bash
mvn verify
java -jar dossier-service/target/dossier-service-1.0.0-SNAPSHOT.jar
```

Les autres services se lancent de la même façon, chacun dans son terminal (sections 10 à 14).
`auth-service` doit tourner pour obtenir un jeton.

`mvn verify` compile les modules et lance les 149 tests Java (17 SOAP, 18 REST,
19 gRPC, 34 GraphQL, 41 orchestration, 5 authentification, 5 Gateway, 10 sécurité commune). Le client web a ses propres 34 tests (`npm test`, section 15).
Résultat attendu : `BUILD SUCCESS`.

Le WSDL est alors disponible sur <http://localhost:8082/ws/dossier?wsdl>.

Avec Docker :

```bash
docker compose up --build
```

Avec Docker, seuls les ports 8080 (Gateway) et 9090 (capteurs) sont publiés : remplacer les
ports 8081 à 8085 de ce guide par 8080 (voir section 14).

La base H2 est enregistrée dans le dossier `data/`. Pour repartir des données initiales,
arrêter le service puis supprimer ce dossier (avec Docker : `docker compose down -v`).

## 4. Le contrat

Espace de noms : `http://healthcare.enicarthage.tn/dossier/v1`
Service `DossierService`, port `DossierPort`, port type `DossierPortType`.

| Opération | Rôle |
|---|---|
| `consulterDossier` | identité, matricule CNAM, code vignette, groupe sanguin, allergies, antécédents |
| `verifierDroitsCNAM` | droits ouverts, taux, motif |
| `emettreFeuilleDeSoins` | enregistre les actes, calcule les montants, émet la feuille certifiée |
| `consulterHistorique` | actes certifiés sur une période (dates facultatives) |
| `comparerGaranties` | part CNAM et reste à charge sous deux prises en charge |

| SOAP Fault | Cas |
|---|---|
| `PatientInconnuFault` | identifiant au bon format mais absent de la base |
| `RequeteInvalideFault` | format d'identifiant ou de date, code d'acte, lettre-clé incohérente, coefficient |

Un message qui ne respecte pas le schéma du WSDL (valeur hors énumération, élément
obligatoire absent) est rejeté par CXF avant d'atteindre le code métier.

**Livrable WSDL** : le service démarré, ouvrir l'URL `?wsdl` et enregistrer le document dans
`contracts/src/main/resources/wsdl/DossierService.wsdl`.

## 5. Données de démonstration

| Patient | Prise en charge | Remarque |
|---|---|---|
| PAT-0001 | PUBLIQUE | possède déjà une feuille de soins du 2026-09-15 |
| PAT-0002 | PRIVEE | |
| PAT-0003 | REMBOURSEMENT | |
| PAT-0004 | PUBLIQUE, expirée fin 2024 | cas « à régulariser » |

| Code acte | Lettre-clé | Coefficient usuel | Catégorie |
|---|---|---|---|
| CONS-GEN | C | 1 | consultation |
| CONS-CARD | CS | 1 | consultation |
| CONS-URG | CS | 1 | urgence |
| URG-DOM | V | 2 | urgence |
| ECG | K | 12 | exploration |
| BIO-NFS | B | 30 | biologie |
| RAD-THX | Z | 15 | exploration |
| CHIR-MIN | KC | 20 | chirurgie |

Tarifs unitaires simulés (dinars) : C 45 ; CS 60 ; V 55 ; K 3,5 ; KC 4 ; B 0,35 ; Z 3.

| Taux simulés | consultation | urgence | chirurgie | biologie | exploration |
|---|---|---|---|---|---|
| PUBLIQUE | 80 | 80 | 80 | 80 | 80 |
| PRIVEE | 80 | 80 | 80 | 50 | 50 |
| REMBOURSEMENT | 50 | 80 | 50 | 50 | 50 |

Montant d'un acte = tarif de la lettre-clé × coefficient. Sans droits ouverts, la feuille
est émise avec une part CNAM nulle.

## 6. Tester avec SoapUI

1. *File → New SOAP Project*, coller `http://localhost:8082/ws/dossier?wsdl`.
2. SoapUI génère une requête par opération.
3. Remplacer son contenu par un fichier de `dossier-service/src/test/resources/requetes/`.
4. Sous la requête, onglet **Headers** : ajouter `Authorization` avec la valeur
   `Bearer <jeton>` (jeton du compte indiqué ci-dessous, section 14).
5. Envoyer et comparer.

| Fichier | Compte | Résultat attendu |
|---|---|---|
| 01-consulter-dossier | medecin | matricule `CNAM-00000001` |
| 02-droits-ouverts | admin | `droitsValides` vrai, taux 80 |
| 03-droits-expires | admin | `droitsValides` faux, pas de taux |
| 04-emettre-feuille | admin | total 102.000, part CNAM 81.600, reste 20.400, empreinte |
| 05-consulter-historique | medecin | actes CONS-CARD et ECG du 2026-09-15 |
| 06-comparer-garanties | admin | écart 12.600 |
| 07-patient-inconnu | medecin | `PatientInconnuFault` |
| 08-date-invalide | admin | `RequeteInvalideFault` |
| 09-lettre-cle-hors-liste | admin | Fault de validation du schéma |

Les tests JUnit envoient ces mêmes fichiers.

## 7. Lien avec le cours

| Notion | Où la trouver |
|---|---|
| Facettes XSD, espaces de noms (ch. 3) | `contracts/.../xsd/feuille-de-soins.xsd` |
| JAX-WS bottom-up, `@WebService`, `@WebMethod`, `@WebParam`, `@WebResult`, `@WebFault` (ch. 4) | `api/` |
| JAXB (ch. 4) | `api/dto/` |
| Contrat, faible couplage, abstraction (ch. 2) | les DTO séparent le contrat des entités |
| Autonomie (ch. 2) | base de données propre au service |

Le chapitre 4 présente JAX-WS comme intégré au JRE depuis Java 6. Il en a été retiré avec
Java 11 : le projet utilise donc Apache CXF, qui implémente les mêmes annotations.

### Parcours d'une requête `emettreFeuilleDeSoins`

1. CXF reçoit l'enveloppe SOAP et la valide avec le schéma du WSDL.
2. JAXB transforme le XML en objets Java.
3. `DossierWebService` appelle `DossierMetier`.
4. Le service vérifie les règles, calcule les montants et enregistre la feuille.
5. La feuille est écrite en XML, validée par le XSD, puis son condensat SHA-256 est calculé.
6. La réponse (ou la SOAP Fault) repart en XML.

### Deux niveaux de contrôle XSD

- Le **WSDL**, généré depuis le Java, contient les types et les énumérations (lettres-clés,
  taux 80/50, prises en charge). Les dates des requêtes y sont des chaînes `AAAA-MM-JJ`,
  contrôlées par le service.
- Le **XSD écrit à la main** décrit la feuille de soins certifiée et ajoute les facettes
  `pattern`, `minInclusive`, `maxInclusive` et `fractionDigits`.

## 8. Limites actuelles

- Authentification et rôles : voir la section 14.
- L'empreinte SHA-256 **simule** la certification ; ce n'est pas une signature électronique.
- Versions : Spring Boot 3.5.16 et Apache CXF 4.1.8. Le support communautaire de
  Spring Boot 3.5 a pris fin au 30 juin 2026.
- Les prochains modules devront être ajoutés dans le `pom.xml` parent.

## 9. En cas d'erreur

| Symptôme | Piste |
|---|---|
| Maven ne télécharge rien | vérifier la connexion ou le proxy |
| `release version 17 not supported` | Maven utilise un JDK trop ancien (`mvn -version`) |
| Port 8082 occupé | ajouter `--server.port=8182` à la commande `java -jar` |
| Autre échec de `mvn verify` | conserver le premier bloc `[ERROR]` en entier pour le diagnostic |

## 10. Service REST `portal-service`

```bash
mvn verify
java -jar portal-service/target/portal-service-1.0.0-SNAPSHOT.jar
```

| Adresse | Contenu |
|---|---|
| <http://localhost:8083/swagger-ui.html> | documentation interactive |
| <http://localhost:8083/v3/api-docs.yaml> | contrat OpenAPI |

**Livrable OpenAPI** : le service démarré, ouvrir `/v3/api-docs.yaml` et enregistrer le fichier
dans `contracts/src/main/resources/openapi/portal.yaml`.

Les exemples d'appels, connexions comprises, sont dans `portal-service/requetes.http`. Dans
Swagger UI, cliquer sur **Authorize** et coller un jeton.

### Ressources (préfixe `/api/portal`)

| Méthode et URI | Action | Codes |
|---|---|---|
| GET `/medecins`, `/medecins/{id}` | consulter les médecins | 200, 404 |
| GET `/creneaux?medecinId=&date=` | créneaux libres à venir | 200, 400 |
| GET `/creneaux/{id}` | lire un créneau | 200, 404 |
| POST `/creneaux` | ouvrir un créneau | 201, 400, 409 |
| GET `/rendez-vous?patientId=` | rendez-vous d'un patient | 200, 400 |
| GET `/rendez-vous/{id}` | lire | 200, 404 |
| POST `/rendez-vous` | réserver, y compris en urgence | 201, 200, 400, 409 |
| PUT `/rendez-vous/{id}` | modifier | 200, 400, 404, 409 |
| DELETE `/rendez-vous/{id}` | annuler et libérer le créneau | 204, 404 |
| GET `/patients/{id}` | profil | 200, 404 |
| PATCH `/patients/{id}` | modifier les coordonnées | 200, 400, 404 |
| GET `/patients/{id}/ordonnances` | ordonnances et prescriptions | 200, 404 |
| POST `/ambulances` | demander une ambulance | 201, 200, 400, 409 |
| GET `/ambulances/{id}` | suivre la demande | 200, 404 |
| PATCH `/ambulances/{id}` | faire avancer le statut | 200, 400, 404, 409 |

### Les 5 règles RESTful du chapitre 5

| Règle | Application |
|---|---|
| 1. URI identifiant les ressources | `/patients/{id}/ordonnances`, filtres en paramètres |
| 2. Méthodes HTTP | GET, POST, PUT (remplacement), PATCH (partiel), DELETE |
| 3. Représentations | JSON par défaut, XML avec `Accept: application/xml` ; codes de statut |
| 4. Liens entre ressources | objet `liens`, dont chaque nom est la relation (`self`, `patient`, `creneau`...) |
| 5. Sans état, jeton | aucune session serveur ; chaque requête porte un jeton JWT (section 14) |

### Comportements à expliquer

- **Urgence.** Avec un `alerteId`, `creneauId` est facultatif : le premier créneau libre est pris.
- **Pas de doublon.** Rejouer la demande pour la même alerte renvoie 200 et la ressource existante.
  L'orchestrateur peut donc réessayer après une panne.
- **Concurrence.** Un verrou optimiste (`@Version`) et une contrainte d'unicité empêchent de
  réserver deux fois un créneau ; le perdant reçoit 409.
- **Erreurs.** Corps au format « problem details » avec un champ `detail`.
- **Créneaux de démonstration.** Ils sont recréés au démarrage quand il n'en reste aucun de libre.

### Limites

- Les rôles par opération sont décrits en section 14.
- Les patients PAT-0001 à PAT-0004 sont recopiés dans la base du portail avec les mêmes
  identifiants que dans le dossier ; leur création automatique n'est pas prévue à ce stade.
- Une annulation supprime le rendez-vous : rejouer ensuite la même alerte en crée un nouveau.

## 11. Service gRPC `telemetry-service` et capteur virtuel

### Démarrer la démonstration dans IntelliJ IDEA

1. Ouvrir le dossier `smart-healthcare`, puis le panneau **Maven** (bord droit) et cliquer sur
   le bouton de rechargement.
2. Dans **Maven → smart-healthcare → Lifecycle**, double-cliquer sur `verify`. Cette étape
   télécharge `protoc` et génère le code Java à partir du `.proto`. Avant elle, les classes
   `Constante` ou `TelemetrieServiceGrpc` apparaissent en rouge : c'est normal.
3. Si elles restent en rouge, clic droit sur le projet → **Maven → Generate Sources and Update Folders**.
4. Lancer avec le triangle vert, dans cet ordre :
   - `TelemetryApplication` : attendre « Serveur gRPC démarré sur le port 9090 » ;
   - `ConsoleAlertes` (module `sensor-simulator`) : elle attend les alertes ;
   - `CapteurSimulateur` : il envoie 30 mesures, une par seconde. Vers la 6e, la console
     affiche une alerte critique.

Pour changer de scénario : menu de la configuration d'exécution → **Edit Configurations** →
champ **Program arguments**, par exemple `--capteur=CAP-0002 --scenario=respiratoire`.

En ligne de commande :

```bash
java -jar telemetry-service/target/telemetry-service-1.0.0-SNAPSHOT.jar
java -jar sensor-simulator/target/sensor-simulator-1.0.0-SNAPSHOT.jar --scenario=chute
```

Avec Docker :

```bash
docker compose up --build -d telemetry-service
docker compose run --rm --build sensor-simulator
docker compose logs -f telemetry-service
```

### Options du capteur

| Option | Valeurs (défaut en premier) |
|---|---|
| `--scenario` | `cardiaque`, `normal`, `modere`, `respiratoire`, `chute`, `hors-ligne` |
| `--capteur` | `CAP-0001` à `CAP-0004` ; le patient et la clé suivent le numéro |
| `--nombre` | `30` ; `0` pour ne jamais s'arrêter |
| `--intervalle` | `1000` (millisecondes) |
| `--serveur` | `localhost:9090` |

La console accepte `--acquitter=true`.

### Les sept appels

| Appel | Mode (chapitre 7) | Appelant | Métadonnée exigée |
|---|---|---|---|
| `EnvoyerConstantes` | bidirectionnel | capteur | `x-cle-capteur` |
| `SynchroniserMesures` | flux client | capteur | `x-cle-capteur` |
| `SAbonnerAlertes` | flux serveur | orchestrateur, tableau de bord | `x-cle-service` |
| `SuivreConstantes` | flux serveur | tableau de bord | `x-cle-service` |
| `AcquitterAlerte` | unaire | orchestrateur | `x-cle-service` |
| `DernieresConstantes` | unaire | tableau de bord | `x-cle-service` |
| `AlertesRecentes` | unaire | tableau de bord | `x-cle-service` |

Clés de démonstration : `demo-cle-capteur-0001` (jusqu'à `0004`) et `demo-cle-service`.

Codes d'erreur : `UNAUTHENTICATED` (clé), `PERMISSION_DENIED` (capteur ou patient d'un autre),
`INVALID_ARGUMENT` (mesure impossible ou champ manquant), `NOT_FOUND`.

### Tester avec BloomRPC ou Postman

1. Importer `contracts/src/main/resources/proto/telemetrie.proto`.
2. Adresse `localhost:9090`, sans TLS.
3. Ajouter la métadonnée, dans BloomRPC sous forme JSON : `{"x-cle-service": "demo-cle-service"}`.
4. Essayer `AlertesRecentes`, puis `SAbonnerAlertes` avec `abonne` = `bloom` et
   `rejouer_non_acquittees` = `true`.

BloomRPC, cité dans le cours, n'est plus maintenu ; Postman sait aussi appeler un service gRPC.

### Détection et alertes

| Constante | Modérée | Critique |
|---|---|---|
| Fréquence cardiaque (bpm) | 40–49 ou 111–130 | < 40 ou > 130 |
| SpO2 (%) | 90–93 | < 90 |
| Fréquence respiratoire (cycles/min) | 8–11 ou 21–29 | < 8 ou ≥ 30 |
| Chute | — | oui |

Ces seuils servent à la simulation ; ils n'ont aucune validation médicale.

Une nouvelle alerte est créée à la première anomalie, en cas d'aggravation, quand une nouvelle
nature apparaît (cardiaque, respiratoire, chute), ou après 60 secondes sans anomalie. Sinon
l'accusé renvoie l'alerte déjà ouverte. **Entre deux essais sur le même patient, attendre
60 secondes ou changer de capteur**, sans quoi aucune nouvelle alerte n'apparaît.

L'alerte est enregistrée avant d'être diffusée. Un abonné qui se reconnecte avec
`rejouer_non_acquittees` reçoit les alertes non acquittées ; il peut en recevoir une deux fois
et doit donc se baser sur `alerte_id`.

### Coupure réseau

Arrêter le serveur pendant que le capteur fonctionne, puis le relancer. Le capteur conserve les
mesures non accusées (1000 au plus), les envoie par `SynchroniserMesures`, puis reprend le
direct. Le serveur ignore les doublons ; une anomalie de moins de 5 minutes déclenche encore
une alerte.

### Lien avec le cours (chapitre 7)

| Notion | Où la trouver |
|---|---|
| Fichier `.proto`, `enum`, `repeated`, `Timestamp` | `contracts/.../proto/telemetrie.proto` |
| Compilation avec `protoc-jar-maven-plugin` | `contracts-grpc/pom.xml` |
| Classe héritant de `...ImplBase` | `api/TelemetrieGrpc` |
| `ServerBuilder`, démarrage du serveur | `config/ServeurGrpc` |
| `StreamObserver` : `onNext`, `onError`, `onCompleted` | serveur et capteur |
| `ManagedChannel`, `usePlaintext()` | capteur et console |
| Stub asynchrone (`newStub`) | `CapteurSimulateur` |
| Stub bloquant (`newBlockingStub`) | `ConsoleAlertes`, tests |

Au-delà du cours : métadonnées et intercepteur pour les clés, échéance (`deadline`), annulation
d'un abonnement.

### Limites

- Canal non chiffré : les clés circulent en clair. TLS serait nécessaire hors développement.
- Les clés de démonstration sont publiques, et il n'existe pas d'appel pour gérer les capteurs.
- Les abonnés sont gardés en mémoire : le service fonctionne en un seul exemplaire.
- Un abonné très lent n'est pas freiné ; les messages s'accumulent en mémoire.
- Les mesures sont conservées sans purge.
- Une seconde chute pendant le délai de silence est rattachée à la première alerte de chute.

## 12. Service GraphQL `dashboard-service`

Le tableau de bord rassemble, en une seule requête, ce que le médecin veut voir. Il possède deux
données (suivi clinique et fiches d'intervention) et lit le reste dans les trois autres services.

### Démarrer dans IntelliJ IDEA

1. Panneau **Maven** : recharger le projet, puis **Lifecycle → verify**.
2. Lancer avec le triangle vert, en laissant chaque application tourner : `AuthApplication`,
   `DossierApplication`, `PortalApplication`, `TelemetryApplication`, `DashboardApplication`.
3. Ouvrir <http://localhost:8084/graphiql> (la page charge ses fichiers depuis Internet).
4. En bas, onglet **Headers**, saisir `{"Authorization": "Bearer <jeton>"}` avec le jeton du
   compte `medecin` (section 14). Il sert aux requêtes et aux abonnements.
5. Lancer `CapteurSimulateur` pour produire des constantes et des alertes.

En ligne de commande :

```bash
java -jar dashboard-service/target/dashboard-service-1.0.0-SNAPSHOT.jar
```

Avec Docker : `docker compose up --build`.

| Adresse | Contenu |
|---|---|
| `POST /graphql` | requêtes et mutations |
| `ws://localhost:8084/graphql` | abonnements |
| <http://localhost:8084/graphiql> | interface de test |
| <http://localhost:8084/graphql/schema> | schéma (SDL) |

### Requêtes à essayer

La fiche d'un patient, composée à partir des trois services :

```graphql
{
  patient(id: "PAT-0001") {
    prenom nom groupeSanguin allergies
    serviceHospitalier pathologie niveauRisque
    telephone adresse ville contactUrgence
    dernieresConstantes { frequenceCardiaque spo2 horodatage }
    alertesRecentes(limite: 3) { gravite motif }
    traitementEnCours { medicament posologie dateFin }
  }
}
```

Le filtrage dynamique (critères combinables, casse ignorée) :

```graphql
{
  patients(filtre: {serviceHospitalier: "cardiologie", niveauRisque: ELEVE}) {
    id nom pathologie
  }
}
```

L'historique de soins, à la demande :

```graphql
{
  patient(id: "PAT-0001") {
    historiqueSoins(depuis: "2026-01-01", limite: 5) { date code libelle }
  }
}
```

Une fiche d'intervention. Seul le rôle `SERVICE` peut la créer : l'orchestrateur fait cet
appel (section 13). Pour l'essayer à la main, utiliser le jeton du compte `orchestrateur` ; la
fiche créée reste ouverte, la clôturer avant de tester le processus.

```graphql
mutation {
  enregistrerIntervention(input: {
    patientId: "PAT-0001", alerteId: "ALERTE-TEST", gravite: CRITIQUE,
    type: AMBULANCE, couverture: A_REGULARISER, statut: OUVERTE
  }) {
    id statut
  }
}
```

```graphql
{
  interventions(statut: OUVERTE) { id type gravite patient { nom } }
}
```

Pour clôturer, avec le jeton du `medecin` :
`mutation { cloturerIntervention(id: "…") { statut } }`, avec l'identifiant reçu.

### Montrer une panne partielle

Arrêter `PortalApplication`, puis relancer la première requête. La réponse contient toujours
l'identité et les constantes ; `telephone`, `traitementEnCours` et les autres champs du portail
valent `null`, et la liste `errors` indique `"service": "portail"`.

### Abonnements

Lancer un abonnement dans GraphiQL, puis démarrer `CapteurSimulateur` (scénario `cardiaque`).
Un onglet ne suit qu'un abonnement à la fois. Postman permet aussi de les tester.

```graphql
subscription {
  alerteRecue { patientId gravite motif mesure { frequenceCardiaque } }
}
```

```graphql
subscription {
  constantes(patientId: "PAT-0001") { frequenceCardiaque spo2 frequenceRespiratoire horodatage }
}
```

```graphql
subscription {
  interventionMiseAJour { id statut type patient { nom } }
}
```

Respecter le délai de 60 secondes entre deux essais sur le même patient (section 11).

### D'où vient chaque champ

| Champs de `Patient` | Source | Protocole | Variable d'adresse |
|---|---|---|---|
| `serviceHospitalier`, `pathologie`, `niveauRisque` | base du tableau de bord | — | — |
| `nom`, `prenom`, `dateNaissance`, `groupeSanguin`, `allergies`, `antecedents`, `historiqueSoins` | `dossier-service` | SOAP | `DOSSIER_URL` |
| `telephone`, `adresse`, `ville`, `contactUrgence`, `traitementEnCours` | `portal-service` | REST | `PORTAIL_URL` |
| `dernieresConstantes`, `alertesRecentes` | `telemetry-service` | gRPC | `TELEMETRIE_ADRESSE` |

Un service n'est appelé que si l'un de ses champs est demandé. L'identité (SOAP) et les
coordonnées (REST) ne sont lues qu'une fois par patient dans une requête.

### Règles

- Une seule fiche ouverte par patient : un nouvel enregistrement la met à jour. Une fiche
  `INCOMPLETE` compte comme ouverte.
- La clôture passe uniquement par `cloturerIntervention` ; la répéter est sans effet.
- Une intervention pour un patient pas encore suivi est acceptée : il est ajouté au service
  « Non affecté ».
- Traitement en cours : prescriptions sans date de fin ou non échues.
- `limite` va de 1 à 100.

### Lien avec le cours

| Notion | Où la trouver |
|---|---|
| Schéma : types, `input`, `enum`, `Query`, `Mutation`, `Subscription` (ch. 6) | `contracts/.../graphql/schema.graphqls` |
| `@QueryMapping`, `@MutationMapping`, `@Argument` | `api/PatientQueryController`, `api/InterventionController` |
| Un resolver par champ, `@SchemaMapping` | `api/PatientFieldsController` |
| `@SubscriptionMapping` et `Flux` | `api/SubscriptionController` |
| Sur-récupération évitée : seuls les champs demandés sont lus | `service/FichePatient` |
| Client SOAP et SOAP Fault (ch. 4) | `client/soap/` |
| Client REST (ch. 5) | `client/PortailRestClient` |
| Stubs bloquant et asynchrone (ch. 7) | `client/TelemetrieGrpcClient` |

**Écart avec le chapitre 4.** Le cours génère le client SOAP avec `wsimport` à partir du WSDL ;
cet outil n'est plus fourni avec le JDK depuis Java 11. L'interface `DossierPortType` et ses types
XML sont donc écrits à la main, avec les noms du WSDL, et le proxy est créé par Apache CXF. La
compilation ne dépend ainsi d'aucun service démarré. **Si le contrat de `dossier-service` change,
mettre à jour `client/soap/`.**

### Limites

- Un abonnement déjà ouvert continue après l'expiration du jeton qui l'a ouvert.
- Les appels sont faits l'un après l'autre. Une liste de N patients demandant `nom` produit N
  appels SOAP (problème N+1 du chapitre 6) : acceptable pour la démonstration ; le corriger
  demanderait une opération de lecture groupée dans les services appelés.
- Si un service ne répond pas, chaque champ concerné peut attendre 3 secondes.
- Abonnés et verrou en mémoire : le service fonctionne en un seul exemplaire.
- Les alertes émises pendant une coupure ne sont pas rejouées dans l'abonnement ; les relire avec
  `alertesRecentes`.

## 13. Orchestrateur `orchestrator-service` (processus métier)

L'orchestrateur enchaîne les quatre services pour prendre en charge une alerte. Les services ne
se connaissent pas pour agir : seul le processus les appelle (chapitre 2, couplage faible par
orchestration). Son interface se limite à la consultation des processus (section 14).

### Le processus

| # | Activité (chapitre 2) | Appel | Protocole |
|---|---|---|---|
| 1 | Réception (`receive`) | `SAbonnerAlertes` | gRPC, flux serveur |
| 2 | Invocation (`invoke`) : dossier et droits | `consulterDossier`, `verifierDroitsCNAM` | SOAP |
| 3 | Choix selon la gravité (`switch`) | critique : `POST /api/portal/ambulances` ; modérée : `POST /api/portal/rendez-vous` | REST |
| 4 | Invocation : fiche du médecin | `interventions`, `enregistrerIntervention` | GraphQL |
| 5 | Invocation : acquittement | `AcquitterAlerte` | gRPC, unaire |

L'étape atteinte est enregistrée dans la base de l'orchestrateur (`InstanceProcessus`, une par
alerte). Étapes : `RECUE → COUVERTURE_VERIFIEE → ACTION_REALISEE → FICHE_PUBLIEE → ACQUITTEE`.
Statuts : `EN_COURS`, `EN_ATTENTE`, `TERMINE`, `ACTION_MANUELLE`.

### Règles

- L'assurance ne bloque jamais une urgence : droits fermés, patient inconnu du dossier ou
  service arrêté donnent `A_REGULARISER`. L'acte vérifié est `URG-DOM` (critique) ou
  `CONS-URG` (modérée).
- Une seule intervention ouverte par patient. Si une fiche `OUVERTE` est au moins aussi grave
  que la nouvelle alerte, aucune nouvelle demande n'est envoyée : la fiche est mise à jour.
- Une aggravation envoie l'ambulance et requalifie la fiche. Le rendez-vous déjà pris n'est pas
  annulé automatiquement.
- Une fiche critique n'est jamais rétrogradée par une alerte modérée.
- Si le personnel clôture une fiche `INCOMPLETE`, les tentatives s'arrêtent.
- L'alerte n'est acquittée qu'une fois la fiche publiée.

### Réactions aux pannes

| Panne | Réaction |
|---|---|
| `dossier-service` arrêté | couverture `A_REGULARISER`, le processus continue |
| `portal-service` arrêté | nouveaux essais après 1, 2 puis 4 s ; ensuite fiche `INCOMPLETE` et un essai toutes les 30 s |
| Le portail refuse la demande (400 ou 422) | fiche `INCOMPLETE`, statut `ACTION_MANUELLE`, alerte acquittée |
| `dashboard-service` arrêté | l'ambulance ou le rendez-vous est demandé quand même ; publication retentée, alerte non acquittée |
| `telemetry-service` arrêté | réabonnement toutes les 5 s ; les alertes non acquittées sont rejouées |
| Orchestrateur redémarré | les instances ouvertes reprennent à leur étape |

Une activité rejouée ne crée pas de doublon : le portail reconnaît l'identifiant d'alerte et le
tableau de bord met à jour la fiche ouverte. Les alertes d'un même patient sont traitées l'une
après l'autre.

### Démonstration dans IntelliJ IDEA

1. La première fois, arrêter les services et supprimer le dossier `data/`. Sinon les alertes non
   acquittées de vos anciens essais seront toutes traitées, et une fiche ouverte à la main
   empêcherait l'envoi d'une nouvelle ambulance.
2. Panneau **Maven** : recharger le projet, puis **Lifecycle → verify**.
3. Lancer `AuthApplication`, `DossierApplication`, `PortalApplication`,
   `TelemetryApplication`, `DashboardApplication`, puis `OrchestratorApplication`.
4. Dans <http://localhost:8084/graphiql>, avec le jeton du `medecin`, ouvrir l'abonnement `interventionMiseAJour`, ou
   relancer cette requête après chaque scénario :

```graphql
{
  interventions {
    id statut gravite type couverture referenceExterne
    patient { nom contactUrgence dernieresConstantes { frequenceCardiaque spo2 } }
  }
}
```

5. Lancer `CapteurSimulateur` et lire la console de l'orchestrateur : chaque ligne commence par
   l'identifiant de l'alerte.

| Essai | Manipulation | Résultat attendu |
|---|---|---|
| Alerte modérée | `--scenario=modere` | rendez-vous urgent, fiche `OUVERTE` |
| Aggravation | puis `--scenario=cardiaque` | ambulance, même fiche devenue `CRITIQUE` |
| Répétition | sans clôturer, attendre 60 s puis relancer `--scenario=cardiaque` | pas de seconde ambulance ; la fiche porte la nouvelle alerte |
| Assurance en panne | clôturer la fiche, arrêter `DossierApplication`, `--scenario=chute` | ambulance, couverture `A_REGULARISER` |
| Portail en panne | clôturer, arrêter `PortalApplication`, `--scenario=cardiaque` | après environ 7 s, fiche `INCOMPLETE` ; relancer le portail : `OUVERTE` en 30 s au plus |
| Reprise | clôturer, arrêter `DashboardApplication`, lancer un scénario ; arrêter et relancer l'orchestrateur, puis le tableau de bord | fiche publiée sans seconde demande |

Arrêter le capteur entre deux essais et respecter 60 secondes entre deux scénarios identiques
(règle anti-répétition, section 11).
La ressource demandée se consulte avec la référence de la fiche :
`http://localhost:8083/api/portal/ambulances/{id}` (jeton `medecin` ou `infirmier`) ou
`.../rendez-vous/{id}` (jeton `patient`, pour les alertes de `PAT-0001`).

En ligne de commande :

```bash
java -jar orchestrator-service/target/orchestrator-service-1.0.0-SNAPSHOT.jar
```

Avec Docker : `docker compose up --build`, puis `docker compose logs -f orchestrator-service`.
Le port 8085 n'est pas publié : les processus se consultent par la Gateway. En local, l'état
de santé est sur <http://localhost:8085/actuator/health>.

### Réglages (`application.properties`)

| Propriété | Valeur proposée |
|---|---|
| `orchestrateur.delais-essais` | `1s,2s,4s` |
| `orchestrateur.delai-reprise` | `30s` |
| `orchestrateur.delai-reconnexion` | `5s` |
| `services.delai-connexion`, `services.delai-reponse` | `2s`, `3s` |

Adresses des services : `DOSSIER_URL`, `PORTAIL_URL`, `TABLEAU_DE_BORD_URL`,
`TELEMETRIE_ADRESSE`, `AUTH_URL`, `AUTH_JWKS_URL`.

### Limites

- Une seule instance de l'orchestrateur : deux instances traiteraient les mêmes alertes.
- Le processus est codé en Java, sans moteur BPEL ni file de messages.
- Une panne d'`auth-service` n'arrête pas aussitôt le processus. Au-delà de quelques minutes,
  les services appelés ne peuvent plus vérifier les jetons (section 14) : les appels sont alors
  retentés comme pour un service en panne.
- Si le tableau de bord est arrêté, une alerte qui suit une intervention déjà terminée déclenche
  une nouvelle demande : l'orchestrateur ne peut pas savoir si la fiche est encore ouverte.

## 14. Sécurité et API Gateway (étape 8)

```
client ──► gateway (8080) ──► auth-service (8081)          connexion, clé publique
              │          ├──► dossier-service (8082)       SOAP
              │          ├──► portal-service (8083)        REST
              │          ├──► dashboard-service (8084)     GraphQL, HTTP et WebSocket
              │          └──► orchestrator-service (8085)  consultation des processus
capteurs ──► telemetry-service (9090)                      gRPC, clé d'appareil
```

Contrôle à deux niveaux : la Gateway vérifie la signature et l'expiration du jeton, puis chaque
service les vérifie à son tour et contrôle le **rôle par opération**. Un service appelé
directement reste donc protégé.

### Démarrer dans IntelliJ IDEA

1. Panneau **Maven** : recharger le projet, puis **Lifecycle → verify**.
2. Lancer `AuthApplication`, `DossierApplication`, `PortalApplication`, `TelemetryApplication`,
   `DashboardApplication`, `OrchestratorApplication`, puis `GatewayApplication`.
3. Lancer `CapteurSimulateur`.

Avec Docker : copier `.env.example` en `.env` (facultatif), puis `docker compose up --build`.

### Comptes de démonstration

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `patient` | `patient-demo` | `PATIENT` (dossier `PAT-0001`) |
| `medecin` | `medecin-demo` | `MEDECIN` |
| `infirmier` | `infirmier-demo` | `INFIRMIER` |
| `admin` | `admin-demo` | `ADMINISTRATEUR` |
| `orchestrateur` | `demo-secret-orchestrateur` | `SERVICE` |
| `tableau-de-bord` | `demo-secret-tableau-de-bord` | `SERVICE` |

Ces mots de passe sont publics et ne protègent que des données fictives. Ils se changent par
des variables d'environnement (liste dans `.env.example`).

### Obtenir un jeton et l'utiliser

PowerShell :

```powershell
$r = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
  -ContentType 'application/json' -Body '{"identifiant":"medecin","motDePasse":"medecin-demo"}'
$r.jeton
Invoke-RestMethod -Uri http://localhost:8080/api/portal/patients/PAT-0001 `
  -Headers @{ Authorization = "Bearer $($r.jeton)" }
```

Linux ou macOS :

```bash
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"identifiant":"medecin","motDePasse":"medecin-demo"}'
curl -i http://localhost:8080/api/portal/patients/PAT-0001 -H "Authorization: Bearer <jeton>"
```

La réponse de connexion contient `jeton`, `type` (`Bearer`), `expireDans` (3600 secondes),
`role` et, pour un patient, `patientId`.

| Outil | Où placer le jeton |
|---|---|
| Fichier `portal-service/requetes.http` (client HTTP d'IntelliJ Ultimate) | rempli automatiquement par les requêtes de connexion |
| Postman | onglet *Authorization*, type *Bearer Token* |
| SoapUI | onglet *Headers* de la requête : `Authorization` = `Bearer <jeton>` |
| Swagger UI | bouton **Authorize** |
| GraphiQL | onglet *Headers* : `{"Authorization": "Bearer <jeton>"}` |
| Client WebSocket | message `connection_init` : `{"Authorization": "Bearer <jeton>"}` |
| Capteur virtuel | aucun jeton : clé d'appareil (section 11) |

### Adresses derrière la Gateway

| Adresse sur `localhost:8080` | Destination | Jeton |
|---|---|---|
| `POST /api/auth/login`, `GET /api/auth/jwks` | auth-service | non |
| `/api/portal/**` | portal-service | oui |
| `/ws/dossier` | dossier-service | oui |
| `/graphql` (HTTP) | dashboard-service | oui |
| `/graphql` (WebSocket) | dashboard-service | dans `connection_init` |
| `GET /api/orchestration/processus`, `/{alerteId}` | orchestrator-service | oui |
| `GET /ws/dossier?wsdl` | contrat WSDL | non |
| `GET /graphql/schema` | contrat SDL | non |
| `GET /docs/portail`, `/docs/authentification`, `/docs/orchestration` | contrats OpenAPI (JSON) | non |

Le contrat gRPC est le fichier `contracts/src/main/resources/proto/telemetrie.proto`.
Les pages Swagger UI et GraphiQL ne passent pas par la Gateway : les utiliser en local.

### Droits par rôle

**Service SOAP**

| Opération | Rôles admis |
|---|---|
| `consulterDossier`, `consulterHistorique` | MEDECIN, SERVICE |
| `verifierDroitsCNAM` | ADMINISTRATEUR, SERVICE |
| `emettreFeuilleDeSoins`, `comparerGaranties` | ADMINISTRATEUR |

**Service REST** (préfixe `/api/portal`)

| Opération | PATIENT | MEDECIN | INFIRMIER | ADMINISTRATEUR | SERVICE |
|---|---|---|---|---|---|
| GET `/medecins`, `/creneaux` | oui | oui | | oui | oui |
| POST `/creneaux` | | | | oui | |
| GET `/patients/{id}`, `.../ordonnances` | le sien | oui | | | oui |
| PATCH `/patients/{id}` | le sien | | | | |
| GET, PUT, DELETE `/rendez-vous` | les siens | | | | |
| POST `/rendez-vous` | pour lui, sans alerte | | | | en urgence |
| POST `/ambulances` | | oui | | | oui |
| GET, PATCH `/ambulances/{id}` | | oui | oui | | |

**Service GraphQL**

| Opération ou champ | Rôles admis |
|---|---|
| `patient` | MEDECIN, INFIRMIER |
| `patients` | MEDECIN, ADMINISTRATEUR |
| `nom`, `prenom` | MEDECIN, INFIRMIER, ADMINISTRATEUR |
| autres champs du dossier et du portail (historique, traitement, coordonnées...) | MEDECIN |
| `dernieresConstantes`, `alertesRecentes`, abonnements | MEDECIN, INFIRMIER |
| `interventions` | MEDECIN, INFIRMIER, SERVICE |
| `Intervention.patient` | MEDECIN, INFIRMIER |
| `enregistrerIntervention` | SERVICE |
| `cloturerIntervention` | MEDECIN |

Les champs `id`, `serviceHospitalier`, `pathologie` et `niveauRisque` suivent la règle de la
requête qui les atteint (`patient` ou `patients`).

**Processus** : MEDECIN et ADMINISTRATEUR, en lecture seule.

### Les appels entre services

L'orchestrateur et le tableau de bord se connectent à `auth-service` avec leur propre compte de
rôle `SERVICE`. Le jeton est gardé en mémoire et renouvelé 5 minutes avant son expiration, ou
après un échec d'appel. Le tableau de bord contrôle d'abord le rôle de l'utilisateur ; ses
appels vers les autres services portent ensuite son jeton de service.

### Démonstration de la sécurité

| Essai | Résultat attendu |
|---|---|
| GET `/api/portal/creneaux` sans jeton | 401 |
| Jeton `patient`, GET `/api/portal/patients/PAT-0002` | 403 |
| Jeton `infirmier`, GET `/api/portal/patients/PAT-0001` | 403 |
| Jeton `medecin`, opération SOAP `emettreFeuilleDeSoins` | SOAP Fault « Accès refusé » |
| Jeton `infirmier`, `{ patient(id: "PAT-0001") { nom historiqueSoins { code } } }` | le nom, puis `null` et une erreur `FORBIDDEN` |
| Abonnement sans jeton | connexion fermée (code 4401) |
| Mot de passe faux | 401, sans préciser la raison |
| Jeton `admin`, GET `/api/orchestration/processus` après un scénario | liste des instances et de leurs étapes |
| Relancer `AuthApplication`, attendre 5 minutes, réutiliser un ancien jeton | 401 : se reconnecter |

### Lien avec le cours

| Notion | Application |
|---|---|
| Sans état, jeton contenant utilisateur, rôle et expiration (ch. 5, règle 5) | JWT ; aucune session sur les serveurs |
| Codes 401 et 403 (ch. 5) | jeton absent ou refusé ; rôle insuffisant |
| Le contrat précise la sécurité (ch. 2) | schéma `bearer` dans les contrats OpenAPI du portail et des processus |
| Le processus est accessible comme un service (ch. 2) | `GET /api/orchestration/processus` |
| Routage et contrôle d'accès, rôles que le ch. 2 attribue à un ESB | la Gateway assure ces deux fonctions ; elle ne transforme pas les messages et n'est pas un ESB |

### Écarts à signaler

- Le chapitre 5 évoque un jeton combiné à l'URL par hachage. Le projet envoie le JWT standard
  dans l'en-tête `Authorization: Bearer`, comme le prévoit la conception.
- Le chapitre 5 cite WS-Security pour SOAP. Le service utilise le même jeton HTTP que les
  autres ; le WSDL ne décrit donc pas la sécurité.
- Le module `security-commons`, absent de la conception, évite de recopier le code de sécurité
  dans quatre services.

### Limites

- Pas de TLS : mots de passe et jetons circulent en clair. À réserver au développement.
- La clé de signature change à chaque redémarrage d'`auth-service` : il faut se reconnecter.
- Ni déconnexion ni révocation : un jeton reste valable jusqu'à son expiration (1 h).
- Aucune protection contre les essais répétés de mots de passe, et pas de gestion des comptes.
- `auth-service` doit rester disponible. Les services gardent sa clé publique en mémoire (5
  minutes par défaut selon la documentation de Spring Security) : après une panne plus longue,
  ils ne peuvent plus vérifier les jetons.

## 15. Client web `web-client` (étape 9)

Application React (Vite) servie sur le port 3000. Elle ne parle qu'à la Gateway (port 8080) :
REST, SOAP, GraphQL (HTTP et WebSocket) et consultation de l'orchestrateur passent tous par elle.

### Installer et démarrer (sans Docker)

1. Installer **Node.js LTS** (version 20 ou plus) depuis <https://nodejs.org>, puis vérifier :
   `node -v` et `npm -v`.
2. Démarrer la plateforme Java (section 14), **Gateway comprise**.
3. Dans un terminal (le terminal d'IntelliJ convient) :

```bash
cd web-client
npm install
npm run dev
```

4. Ouvrir <http://localhost:3000> et se connecter avec un compte du tableau ci-dessous. La page de
   connexion n'affiche volontairement aucun compte : recopier l'identifiant et le mot de passe d'ici.

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `patient` | `patient-demo` | Patient (dossier `PAT-0001`) |
| `medecin` | `medecin-demo` | Médecin |
| `infirmier` | `infirmier-demo` | Infirmier |
| `admin` | `admin-demo` | Administrateur |

Les comptes `orchestrateur` et `tableau-de-bord` (section 14) sont techniques : le client web les refuse.

| Commande | Effet |
|---|---|
| `npm run dev` | serveur de développement, port 3000 |
| `npm test` | 34 tests (appels HTTP, écrans, protocole WebSocket) |
| `npm run build` | version de production dans `dist/` |

Si la Gateway n'est pas sur `http://localhost:8080`, copier `.env.example` en `.env` et régler
`VITE_API_URL`.

Avec Docker : `docker compose up --build` publie le client sur <http://localhost:3000>. L'adresse de la
Gateway est écrite dans le code à la construction (argument `VITE_API_URL` du `docker-compose.yml`) ;
c'est celle que le **navigateur** utilise, donc `http://localhost:8080`.

### Écrans par rôle

| Rôle | Écrans |
|---|---|
| `PATIENT` | Rendez-vous (créneaux, prise, modification, annulation), Ordonnances, Mon profil |
| `MEDECIN` | Interventions, Alertes en direct, Patients (+ fiche complète), Processus |
| `INFIRMIER` | Interventions, Alertes en direct, fiche limitée (sans dossier médical détaillé) |
| `ADMINISTRATEUR` | Patients (liste), Processus, Créneaux (ouverture), Droits et garanties (SOAP) |

Une seule table (`src/auth/roles.js`) décrit les écrans : elle construit le menu et refuse l'accès
aux routes interdites. Ce contrôle améliore l'affichage ; **la sécurité réelle reste celle des
services** (section 14), qui répondent 403 si le rôle ne convient pas.

### Fonctionnement

- Connexion : `POST /api/auth/login`. Le jeton est gardé dans `sessionStorage` (perdu à la fermeture
  de l'onglet) et la session s'arrête à l'expiration.
- Une réponse 401 déconnecte l'utilisateur ; les messages d'erreur viennent du champ `detail` des
  réponses.
- GraphQL : la requête de la fiche patient dépend du rôle (un infirmier ne demande pas les champs
  réservés au médecin, sinon le service les refuserait).
- Temps réel : les abonnements GraphQL (interventions, alertes, constantes) utilisent
  `graphql-ws`. Le jeton est envoyé dans le message `connection_init` (`Authorization: Bearer …`),
  car un navigateur ne peut pas ajouter d'en-tête à une connexion WebSocket. Une connexion par
  session, reconnexion automatique sauf refus du jeton.
- SOAP : l'écran « Droits et garanties » construit l'enveloppe XML, l'envoie à `/ws/dossier` et
  lit la réponse ou le `Fault`.

### Limites

- Jeton dans `sessionStorage` : lisible par tout script de la page (risque XSS). Pas de jeton de
  rafraîchissement ; après 1 h il faut se reconnecter.
- Pas de TLS (voir section 14).
- Tests vérifiés avec un faux serveur et un vrai serveur `graphql-ws`. Le client n'a **pas** été
  exécuté ici contre la vraie Gateway Java, ni l'image Docker construite : à contrôler sur votre
  poste (voir le scénario ci-dessous).

### Données de démonstration

Les noms sont fictifs et d'inspiration tunisienne.

| Patient | Nom | Naissance | Service | Risque | Couverture |
|---|---|---|---|---|---|
| `PAT-0001` | Amine Trabelsi | 14/03/1958 | Cardiologie | élevé | publique, valide |
| `PAT-0002` | Salma Jebali | 02/07/1972 | Pneumologie | modéré | privée, valide |
| `PAT-0003` | Youssef Mansouri | 23/11/1990 | Médecine générale | faible | remboursement, valide |
| `PAT-0004` | Ines Gharbi | 09/01/1965 | Endocrinologie | modéré | **expirée** (à régulariser) |

Médecins du portail : `MED-0001` Dr Karim Bouazizi (cardiologie), `MED-0002` Dr Sonia Chaabane
(médecine générale).

Au démarrage de `dashboard-service`, quatre fiches (créées une seule fois) d'intervention sont créées pour que la
liste du médecin ne soit pas vide : deux **ouvertes** (`PAT-0002`, rendez-vous urgent ;
`PAT-0004`, couverture à régulariser) et deux **clôturées** (`PAT-0001` et `PAT-0003`,
ambulance). Une alerte reçue pour un patient ayant déjà une fiche ouverte met cette fiche à
jour au lieu d'en créer une autre ; une alerte du capteur `CAP-0001` (`PAT-0001`) crée une
cinquième fiche. Pour repartir de ces données : arrêter les services et supprimer les dossiers
`data/` (les bases H2 sont des fichiers).

### Scénario de vérification

1. Connexion `medecin` : Interventions → apparaît la liste ; ouvrir une fiche patient.
2. Lancer `CapteurSimulateur` avec une valeur critique : l'alerte apparaît en direct dans « Alertes
   en direct » sans recharger la page.
3. Connexion `patient` : réserver puis annuler un rendez-vous ; modifier le profil.
4. Connexion `admin` : ouvrir un créneau ; vérifier un droit CNAM (`PAT-0001`, `CONS-GEN`).
5. Connexion `infirmier`, puis saisir `/patients` dans l'adresse : redirection (écran interdit).

## 16. Tests de bout en bout et documentation (étape 10)

### Scénario de bout en bout

`e2e/scenario.mjs` joue, à travers la Gateway, ce qu'un utilisateur ferait à la main. Aucune
dépendance : Node 18 ou plus (Node 22 ou plus pour le contrôle WebSocket, ignoré sinon).

1. Démarrer toute la plateforme (section 14), Gateway comprise.
2. Depuis `smart-healthcare` :

```bash
node e2e/scenario.mjs
```

Si la Gateway n'est pas sur `http://localhost:8080` : variable `GATEWAY` (PowerShell :
`$env:GATEWAY="http://autre:8080"; node e2e/scenario.mjs`).

| Groupe | Contrôles |
|---|---|
| Contrats publics | health, WSDL, SDL, trois documents OpenAPI |
| Authentification | mot de passe faux (401), connexion des quatre rôles |
| Sécurité | sans jeton, jeton falsifié, dossier d'un autre patient, rôle insuffisant (401/403) |
| REST | créneaux libres, réservation, modification, annulation |
| SOAP | droits CNAM (taux 80 ou 50), refus pour le médecin, patient inconnu, comparaison des garanties |
| GraphQL | fiche du médecin, champ refusé à l'infirmier, filtrage des patients |
| WebSocket | refus sans jeton (4401), acceptation avec jeton |
| Orchestration | consultation des processus par l'administrateur et le médecin |

Chaque ligne affiche `OK` ou `ECHEC` avec la cause ; le code de sortie est 1 s'il y a un échec.
Le test de réservation a besoin d'au moins deux créneaux libres pour MED-0001 : redémarrer
`portal-service` recrée les données de démonstration.

**Alerte réelle** (capteur gRPC, orchestrateur, SOAP, REST, GraphQL) :

```bash
node e2e/scenario.mjs --alerte
```

Le script affiche « En attente d'une nouvelle alerte » : **à ce moment seulement**, lancer
`CapteurSimulateur` (`--scenario=cardiaque`). Le script attend jusqu'à 90 s (`DELAI_ALERTE`,
en secondes) une nouvelle instance terminée dans l'orchestrateur, puis contrôle la couverture
(SOAP), l'ambulance ou le rendez-vous urgent (REST) et la fiche visible du médecin (GraphQL).
Une alerte déjà traitée avant le lancement du script n'est pas comptée.

Ce scénario s'ajoute aux 149 tests Java et aux 34 tests du client web ; il ne les remplace pas.

### Documentation technique

Le projet fournit les quatre contrats exigés :

| Protocole | Contrat | Où le trouver |
|---|---|---|
| SOAP | WSDL | `GET /ws/dossier?wsdl` ; types dans `contracts/.../xsd/` |
| REST | OpenAPI | `GET /docs/portail`, `/docs/authentification`, `/docs/orchestration` |
| GraphQL | SDL | `GET /graphql/schema` ; fichier `contracts/.../graphql/schema.graphqls` |
| gRPC | .proto | `contracts/.../proto/telemetrie.proto` |

Pour les ranger en fichiers (à joindre au rapport), plateforme démarrée :

```bash
node docs/exporter-contrats.mjs
```

Le dossier `docs/contrats/` est alors rempli (WSDL, SDL, trois JSON OpenAPI, .proto).
Le rapport technique final de l'étape 10 est un document distinct remis avec l'archive.
