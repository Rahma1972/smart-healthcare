# Smart Healthcare

Une plateforme d'hôpital connecté et de suivi de santé à domicile, construite avec des microservices
qui parlent quatre langages différents : **SOAP, REST, GraphQL et gRPC**.

Quand le capteur d'un patient détecte une anomalie grave, la plateforme réagit toute seule :
elle vérifie sa couverture d'assurance, déclenche une ambulance ou un rendez-vous urgent, et place
une fiche d'intervention sous les yeux du médecin, en quelques secondes.

> Toutes les données (patients, matricules, tarifs, taux) sont **fictives**. Le projet sert à
> apprendre et à démontrer une architecture, pas à soigner quelqu'un.

---

## Pourquoi ce projet existe

Un hôpital réel n'a pas un seul logiciel. Il a un vieux système de dossiers patients, un portail
web pour les rendez-vous, des tableaux de bord pour le personnel et des capteurs qui envoient des
mesures en continu. Chacun a été écrit à une époque différente, avec sa propre technologie.

Nous avons voulu montrer qu'on peut les faire travailler ensemble sans tout réécrire : chaque
service garde son protocole, et un service chef d'orchestre assemble le tout derrière une porte
d'entrée unique.

## Ce que l'on peut faire

| Qui | Ce qu'il peut faire |
|---|---|
| **Patient** | Voir les créneaux libres, prendre, modifier et annuler un rendez-vous, consulter ses ordonnances, mettre à jour son profil |
| **Médecin** | Suivre les interventions, recevoir les alertes en direct, ouvrir la fiche complète d'un patient (profil, constantes, alertes, traitement) |
| **Infirmier** | Voir les interventions et les alertes, avec une fiche limitée (sans le dossier médical détaillé) |
| **Administrateur** | Ouvrir des créneaux, vérifier les droits d'assurance, comparer deux prises en charge |
| **Capteur** | Envoyer des mesures (fréquence cardiaque, oxygène, respiration, chute) et déclencher des alertes |

## Comment c'est construit

```
 navigateur ──► client web (3000)
                    │
                    ▼
              API Gateway (8080) ──► auth-service (8081)          connexion, jetons
                    │            ├──► dossier-service (8082)       SOAP
                    │            ├──► portal-service (8083)        REST
                    │            ├──► dashboard-service (8084)     GraphQL
                    │            └──► orchestrator-service (8085)  processus métier
 capteurs ──► telemetry-service (9090)                             gRPC
```

| Service | Rôle | Protocole |
|---|---|---|
| `dossier-service` | Dossier patient, droits d'assurance, feuilles de soins certifiées | **SOAP** |
| `portal-service` | Rendez-vous, créneaux, ordonnances, profil, ambulances | **REST** |
| `dashboard-service` | Fiche patient sur mesure, filtres, interventions, alertes en direct | **GraphQL** |
| `telemetry-service` | Reçoit les mesures des capteurs, détecte les seuils, diffuse les alertes | **gRPC** |
| `orchestrator-service` | Enchaîne les services quand une alerte arrive | appelle les quatre |
| `auth-service` | Connexion et émission des jetons | REST |
| `gateway` | Seule porte d'entrée : vérifie le jeton et route les requêtes | HTTP |
| `web-client` | Interface web adaptée à chaque rôle | React |
| `sensor-simulator` | Capteur virtuel pour la démonstration | gRPC |

### Pourquoi quatre protocoles ?

Chacun est le bon choix pour son travail :

- **SOAP** pour des données officielles, avec un contrat strict. Il joue le rôle d'un système
  d'assurance maladie.
- **REST** pour des ressources simples : un rendez-vous se crée, se lit, se modifie, s'annule.
- **GraphQL** quand le client veut choisir exactement ses données, par exemple tout savoir d'un
  patient en une seule requête.
- **gRPC** pour le temps réel : messages compacts, flux continus, très faible délai.

## Une alerte, de bout en bout

1. Le capteur d'un patient envoie ses mesures. Une fréquence cardiaque de 150 dépasse le seuil
   critique : une alerte est créée (**gRPC**).
2. L'orchestrateur la reçoit et vérifie la couverture du patient (**SOAP**). Une urgence n'est jamais
   bloquée par l'assurance : si les droits sont expirés, la fiche est simplement marquée « à régulariser ».
3. Il demande une ambulance si l'alerte est critique, ou un rendez-vous urgent si elle est modérée
   (**REST**).
4. Il publie la fiche d'intervention, qui apparaît chez le médecin sans recharger la page
   (**GraphQL**).
5. Il confirme à la télémétrie que l'alerte est prise en charge (**gRPC**).

Si un service est en panne, l'orchestrateur réessaie (après 1, 2 puis 4 secondes, puis toutes les 30
secondes), publie une fiche « incomplète » pour que l'alerte reste visible, et ne crée jamais deux
ambulances pour la même alerte.

## Démarrer

### Ce qu'il faut

- JDK 17 ou plus et Maven 3.9 ou plus
- Node.js 20 ou plus (pour le client web)
- Docker (facultatif, pour tout lancer d'une commande)

### Avec Docker

```bash
cp .env.example .env     # facultatif : changer les mots de passe de démonstration
docker compose up --build
```

Le client web est ensuite sur <http://localhost:3000>. Seuls les ports 8080 (Gateway) et 9090
(capteurs) sont ouverts vers l'extérieur ; les autres services restent dans le réseau Docker.

### Sans Docker (IntelliJ IDEA ou terminal)

```bash
mvn verify               # compile, génère le code gRPC et lance les tests
```

Puis lancer les applications Spring Boot, dans cet ordre, en attendant le démarrage de chacune :

1. `AuthApplication`
2. `DossierApplication`, `PortalApplication` et `TelemetryApplication`
3. `DashboardApplication`, puis `OrchestratorApplication`
4. `GatewayApplication`

Enfin le client web :

```bash
cd web-client
npm install
npm run dev
```

### Se connecter

La page de connexion n'affiche aucun compte : recopiez-en un depuis ce tableau.

| Identifiant | Mot de passe | Rôle |
|---|---|---|
| `patient` | `patient-demo` | Patient (dossier `PAT-0001`) |
| `medecin` | `medecin-demo` | Médecin |
| `infirmier` | `infirmier-demo` | Infirmier |
| `admin` | `admin-demo` | Administrateur |

Ces mots de passe sont publics et ne protègent que des données fictives.

### Déclencher une alerte pour un patient

Ouvrez la page **Alertes en direct** (compte médecin), puis lancez le capteur virtuel.

Dans IntelliJ, ouvrez `CapteurSimulateur.java` et réglez les deux constantes du haut du fichier :

```java
static final String PATIENT_A_SIMULER = "PAT-0003";   // PAT-0001 à PAT-0004
static final String SCENARIO_A_SIMULER = "cardiaque"; // ou respiratoire, chute, modere, normal
```

Puis cliquez sur le triangle vert. En ligne de commande :

```bash
java -jar sensor-simulator/target/sensor-simulator-1.0.0-SNAPSHOT.jar --patient=PAT-0002 --scenario=chute
```

Quatre patients de démonstration existent (`PAT-0001` à `PAT-0004`) ; chacun a son capteur
(`CAP-0001` à `CAP-0004`). Une alerte identique pour un même patient n'est pas recréée pendant 60
secondes : changez de patient ou de scénario pour en provoquer une nouvelle.

| Scénario | Ce qui se passe |
|---|---|
| `cardiaque` | Fréquence cardiaque hors limites, alerte critique |
| `respiratoire` | Oxygène bas ou respiration anormale, alerte critique |
| `chute` | Chute détectée, alerte critique |
| `modere` | Valeurs inquiétantes mais pas critiques, rendez-vous urgent |
| `normal` | Aucune alerte |
| `hors-ligne` | Mesures de la dernière heure renvoyées d'un coup après une coupure |

## Les contrats d'API

Chaque service est décrit par un contrat lisible par les machines.

| Protocole | Contrat | Où le trouver |
|---|---|---|
| SOAP | WSDL et XSD | `/ws/dossier?wsdl` ; types dans `contracts/src/main/resources/xsd/` |
| REST | OpenAPI | `/docs/portail`, `/docs/authentification`, `/docs/orchestration` ; Swagger UI sur le port 8083 |
| GraphQL | SDL | `/graphql/schema` ; fichier `contracts/src/main/resources/graphql/schema.graphqls` |
| gRPC | Protocol Buffers | `contracts/src/main/resources/proto/telemetrie.proto` |

Pour les ranger dans des fichiers, plateforme démarrée : `node docs/exporter-contrats.mjs` remplit le
dossier `docs/contrats/`.

## Sécurité

- La connexion délivre un **jeton JWT** signé en RS256, valable une heure.
- La Gateway vérifie la signature et l'expiration, puis **chaque service les revérifie** et contrôle
  le rôle pour chaque opération : un service appelé directement reste protégé.
- Cinq rôles : patient, médecin, infirmier, administrateur et un rôle technique pour les appels
  entre services.
- Les capteurs s'authentifient avec une clé d'appareil et ne peuvent envoyer que les mesures de
  leur propre patient.

## Tests

| Niveau | Commande | Contenu |
|---|---|---|
| Java | `mvn verify` | 149 tests : services, orchestration, authentification, Gateway, sécurité |
| Client web | `cd web-client && npm test` | 34 tests : appels HTTP, écrans par rôle, WebSocket |
| Bout en bout | `node e2e/scenario.mjs` | 37 contrôles à travers la Gateway : sécurité, quatre protocoles, WebSocket, orchestration |
| Alerte réelle | `node e2e/scenario.mjs --alerte` | attend une vraie alerte du capteur et suit le processus jusqu'à la fiche |

Pour l'alerte réelle, lancez le capteur dès que le script affiche « En attente d'une nouvelle alerte ».

## Structure du dépôt

```
smart-healthcare/
├── contracts/             contrats partagés (XSD, proto, GraphQL)
├── contracts-grpc/        code Java généré à partir du .proto
├── security-commons/      rôles et jetons communs aux services
├── gateway/               API Gateway
├── auth-service/          connexion et jetons
├── dossier-service/       service SOAP
├── portal-service/        service REST
├── dashboard-service/     service GraphQL
├── telemetry-service/     service gRPC
├── orchestrator-service/  processus métier
├── sensor-simulator/      capteur virtuel et console d'alertes
├── web-client/            interface React
├── e2e/                   scénario de bout en bout
├── docs/                  export des contrats
└── docker-compose.yml
```

Chaque service Java a son propre `Dockerfile`, construit en deux étapes (compilation avec Maven, puis
image Java légère exécutée sans droits d'administrateur). Chaque service possède sa propre base de
données.

## Limites connues

Ce projet est une démonstration, pas un produit. Voici ce qu'il ne fait pas encore :

- Pas de chiffrement TLS : tout circule en clair sur la machine locale.
- Pas de révocation de jeton : un jeton reste valable jusqu'à son expiration.
- La clé de signature change à chaque redémarrage du service d'authentification : il faut alors se
  reconnecter.
- Bases H2 de démonstration, pas de base persistante de production.
- Une seule instance de l'orchestrateur : deux instances traiteraient les mêmes alertes.
- Le service SOAP utilise le même jeton que les autres services au lieu de WS-Security.
- Les seuils d'alerte servent à la simulation, ils n'ont aucune validité médicale.

## Idées pour la suite

- TLS et gestion des secrets en dehors du code
- Bases de données persistantes
- WS-Security pour le service SOAP
- Un courtier de messages pour découpler l'orchestrateur
- Supervision et traçage distribué entre les services

## Auteures

Réalisé par **Rahma Tobji** et **Yasmine**, élèves ingénieures à l'ENICarthage.
