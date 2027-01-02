# Projet Ebank — Partie 1 : Architecture microservices

## Description

Ce projet de TP met en place une application bancaire distribuée avec Spring Boot et Spring Cloud, en suivant la [partie 1 du cours](https://www.youtube.com/watch?v=cdFz3VemT1Q). Il permet de consulter les clients et leurs comptes bancaires, de découvrir les services dynamiquement et de gérer l'indisponibilité du service client.

## Architecture

```mermaid
flowchart TD
    U[Client REST / Swagger / Postman] --> G[Gateway : 9999]
    G --> C[Customer Service : 8056]
    G --> B[Ebank Service : 8057]
    B -->|OpenFeign + Resilience4J| C
    C --> H1[(H2 Customer)]
    B --> H2[(H2 Ebank)]
    C -. Enregistrement .-> E[Eureka : 8761]
    B -. Enregistrement .-> E
    G -. Découverte .-> E
```

## Technologies

Java 21, Maven, Spring Boot, Spring Cloud, Spring Data JPA, H2, Lombok, Netflix Eureka, Spring Cloud Gateway, OpenFeign, Resilience4J et SpringDoc OpenAPI (Swagger UI).

## Structure et démarrage

| Module | Rôle | Port |
| --- | --- | ---: |
| `discovery-service` | Annuaire Eureka | 8761 |
| `customer-service` | Gestion des clients | 8056 |
| `ebank-service` | Gestion des comptes bancaires | 8057 |
| `gateway-service` | Point d'entrée des API | 9999 |

Démarrer les quatre applications dans IntelliJ, en commençant par Discovery Service, puis Customer Service, Ebank Service et Gateway Service. Les laisser fonctionner simultanément. Java 21 est requis.

## Endpoints de test

| Méthode | URL | Description |
| --- | --- | --- |
| GET | `http://localhost:8056/customers` | Liste des clients |
| GET | `http://localhost:8056/customers/1` | Client par ID |
| GET | `http://localhost:8057/accounts` | Liste des comptes |
| GET | `http://localhost:8057/accounts/{id}` | Compte et informations du client |
| GET | `http://localhost:9999/customer-service/customers` | Clients via Gateway |
| GET | `http://localhost:9999/ebank-service/accounts` | Comptes via Gateway |

Remplacer `{id}` par un identifiant obtenu dans la liste des comptes. Les identifiants peuvent changer au redémarrage. Les routes Gateway ci-dessus supposent le routage dynamique avec les noms de services en minuscules.

Interfaces : [Eureka](http://localhost:8761), [Swagger Customer](http://localhost:8056/swagger-ui.html), [Swagger Ebank](http://localhost:8057/swagger-ui.html).

## Tests et résultats

- **Eureka :** enregistrement des microservices dans le serveur de découverte.
- **Swagger UI :** consultation et test des endpoints REST.
- **OpenFeign :** la consultation d’un compte par son identifiant retourne les informations du client associé.
- **Resilience4J :** lorsque Customer Service est arrêté, le service bancaire reste accessible et le fallback retourne `Not Available` pour le nom et l’adresse e-mail du client.
- **Gateway :** accès aux services via le port 9999.
- **Postman :** les requêtes GET du tableau peuvent être utilisées pour vérifier le statut HTTP `200 OK`. Les résultats de ces tests ne sont pas encore confirmés.

## Conclusion

Cette première partie du projet met en pratique une architecture microservices avec Spring Cloud, la découverte dynamique des services, le routage, la communication interservices et la tolérance aux pannes.

---

# Projet Ebank — Partie 2 : Agent IA et MCP

## Description

Cette deuxième partie, basée sur la [partie 2 du cours](https://www.youtube.com/watch?v=JHvxSZTWSsY), ajoute un chatbot à l'application bancaire. L'utilisateur pose une question en langage naturel et l'agent IA interroge les microservices avec le protocole MCP (Model Context Protocol).

## Architecture

```mermaid
flowchart LR
    U[Navigateur / Swagger] --> BOT[Ebank Bot : 8058]
    TG[Telegram] --> BOT
    DC[Discord] --> BOT
    BOT -->|API compatible OpenAI| LLM[LLM : Groq]
    BOT -->|MCP Streamable HTTP| C[Customer Service : 8056]
    BOT -->|MCP Streamable HTTP| B[Ebank Service : 8057]
    BOT -. Enregistrement .-> E[Eureka : 8761]
```

## Technologies ajoutées

Spring AI 1.1.2 (client OpenAI, serveur MCP, client MCP), Groq (`openai/gpt-oss-120b`), Telegram Bots 6.9.7.1 et Spring Boot Starter Discord 5.0.4.

## Fonctionnement

- **Serveurs MCP :** les méthodes de `CustomerService` et `EbankService` sont exposées avec `@McpTool`, sur le endpoint `/mcp` de chaque service.
- **Client MCP :** au démarrage, `ebank-bot` se connecte aux deux serveurs et découvre leurs outils.
- **Agent :** `EbankAIAgent` contient la mémoire de conversation, les outils et le prompt système qui limite les réponses aux clients et aux comptes.
- **Canaux :** le même agent sert au contrôleur REST et aux clients Discord et Telegram.

| Service | Outils MCP exposés |
| --- | --- |
| `customer-service` | `getAllCustomers`, `findCustomerById`, `saveCustomer` |
| `ebank-service` | `getAllBankAccounts`, `getBankAccountById`, `save` |

## Configuration

Les clés ne sont pas publiées dans le dépôt. Dans `ebank-bot/src/main/resources`, copier `secrets.properties.example` sous le nom `secrets.properties`, puis remplir :

```properties
OPENAI_API_KEY=
DISCORD_TOKEN=
TELEGRAM_TOKEN=
TELEGRAM_BOT_USERNAME=
```

`OPENAI_API_KEY` contient la clé Groq. Pour activer Telegram et Discord, décommenter dans `application.properties` :

```properties
spring.profiles.active=discord,telegram
```

Pour utiliser un seul des deux, garder uniquement son nom, par exemple `spring.profiles.active=telegram`.

## Démarrage

Démarrer dans cet ordre : Discovery Service, Customer Service, Ebank Service, Gateway Service, puis Ebank Bot. Le bot démarre en dernier, car il se connecte aux serveurs MCP.

## Tester le chatbot

Depuis l'ajout de Keycloak, `/chat` demande un JWT : utiliser la page Chatbot d'Angular. Les URL ci-dessous datent de la partie 2.

| URL | Description |
| --- | --- |
| `http://localhost:8058/chat?query=Bonjour` | Test du LLM |
| `http://localhost:8058/chat?query=Je veux la liste des clients` | Appel du serveur MCP de Customer Service |
| `http://localhost:8058/chat?query=Je veux les comptes du client 1` | Appel du serveur MCP d'Ebank Service |
| `http://localhost:9999/ebank-bot/chat?query=Je veux la liste des clients` | Chatbot via Gateway |

## Avancement

| Fonctionnalité | État |
| --- | --- |
| Agent IA, mémoire et prompt système | Réalisé |
| Serveurs MCP et client MCP | Réalisé et testé |
| Client REST | Réalisé et testé |
| Client Discord | Code réalisé, test à faire |
| Client Telegram | Réalisé et testé |

## Résultats

### Client REST

Question posée : « Je veux la liste des clients ». L'agent récupère les données de Customer Service via MCP :

![Liste des clients retournée par le chatbot](docs/images/chat-liste-clients.png)

### Client Telegram

Le bot Telegram utilise le même agent. Il répond aux questions sur les clients (Customer Service) et sur les comptes (Ebank Service) :

| « Liste des clients » | « Les comptes du client 1 » |
| --- | --- |
| <img src="docs/images/telegram-liste-clients.png" alt="Liste des clients dans Telegram" width="320"> | <img src="docs/images/telegram-comptes-client.png" alt="Comptes du client 1 dans Telegram" width="320"> |

---

# Projet Ebank — Partie 3 : Front-end Angular

## Description

Cette troisième partie, basée sur la [partie 3 du cours](https://www.youtube.com/watch?v=wDheR7_2jkQ), ajoute une interface web Angular. Elle communique avec les microservices en passant par la Gateway.

## Technologies

Angular 22, Bootstrap 5.3, Bootstrap Icons et ngx-markdown.

## Fonctionnement

- **Navigation :** le menu Bootstrap utilise `routerLink` et la page choisie s'affiche dans `<router-outlet>`.
- **Liste des comptes :** le composant `Accounts` appelle `http://localhost:9999/ebank-service/accounts` avec `HttpClient` et affiche la réponse avec le pipe `async`.
- **État de la requête :** `AccountListState` contient les comptes ou un message d'erreur. Les opérateurs RxJS `map` et `catchError` créent cet état, et la page affiche le tableau ou l'erreur.
- **Chargement :** un intercepteur HTTP active `LoadingService` avant chaque requête et le désactive à la fin, ce qui affiche un spinner.
- **Chatbot :** la page `/bot` envoie la question à l'agent IA via la Gateway et met la réponse en forme avec `ngx-markdown`.
- **Streaming :** `ebank-bot` expose `/chat/stream`, qui retourne un `Flux<String>`. Angular lit les morceaux reçus avec `observe: 'events'` et `reportProgress`.
- **CORS :** la Gateway autorise les requêtes venant de `http://localhost:4200`.

## Démarrage

Démarrer Discovery Service, Customer Service, Ebank Service, Gateway Service et Ebank Bot, puis :

```bash
cd angular-front
npm install
ng serve
```

L'application est disponible sur `http://localhost:4200`.

## Résultats

Projet Angular créé :

![Page de démarrage Angular](docs/images/angular-demarrage.png)

Liste des comptes récupérée via la Gateway :

![Liste des comptes dans Angular](docs/images/angular-liste-comptes.png)

Formulaire du chatbot :

![Formulaire du chatbot dans Angular](docs/images/angular-formulaire-bot.png)

Réponse du chatbot, obtenue via MCP et affichée en tableau :

![Réponse du chatbot dans Angular](docs/images/angular-chatbot.png)

---

# Projet Ebank — Partie groupe : Crédit, MCP et Telegram

## Description

Cette partie ajoute `credit-service`, un microservice de demandes de crédit avec sa propre base. Le client dépose une demande depuis Angular ou depuis Telegram, et le conseiller l'accepte ou la refuse avec un motif.

## Architecture

```mermaid
flowchart LR
    A[Angular] -->|REST| G[Gateway : 9999]
    G --> CR[Credit Service : 8059]
    TG[Telegram] --> BOT[Ebank Bot : 8058]
    BOT -->|MCP après confirmation| CR
    CR --> DB[(H2 Credit)]
```

Schéma complet du projet, rôle de Keycloak et détail des deux parcours de dépôt : [docs/architecture.md](docs/architecture.md).

## API

Via la Gateway : `http://localhost:9999/credit-service`. Directement : [Swagger Credit](http://localhost:8059/swagger-ui.html).

| Méthode | URL | Rôle |
| --- | --- | --- |
| POST | `/api/credits` | Client |
| GET | `/api/credits/mes-demandes` | Client |
| GET | `/api/credits/{reference}` | Client propriétaire ou conseiller |
| GET | `/api/credits` | Conseiller |
| PUT | `/api/credits/{reference}/decision` | Conseiller |
| GET | `/api/credits/statistiques?debut=2026-12-01&fin=2026-12-31` | Conseiller |
| POST | `/api/telegram/code` | Client |
| GET, DELETE | `/api/telegram/association` | Client |

Corps du dépôt : `{"montant": 50000, "duree": 24}`. Corps de la décision : `{"acceptee": true, "motif": "Bon dossier"}`.

**Sécurité :** chaque requête doit porter un JWT de Keycloak (`Authorization: Bearer ...`). `credit-service` vérifie lui-même la signature, puis lit le rôle dans `realm_access.roles` et le client dans `customerId`. Sans token valide : 401. Mauvais rôle ou demande d'un autre client : 403.

## Commandes Telegram

| Commande | Effet |
| --- | --- |
| `/lier CODE` | Associe le compte Telegram avec le code généré par `/api/telegram/code` (valable 5 minutes, une seule fois) |
| `/credit` | Montant, durée, récapitulatif, puis Confirmer ou Annuler |
| `/mesdemandes` | Statut de ses propres demandes (extension) |
| `/annuler` | Abandonne la demande en cours |

## Choix techniques

- Avant la confirmation, le brouillon reste dans le bot : un échange interrompu ne crée aucune demande.
- Les outils MCP reçoivent le `chatId`, jamais le `customerId`. Le client est retrouvé avec l'association vérifiée.
- Les outils MCP de crédit ne sont pas donnés au LLM. Le code les appelle après le clic sur Confirmer.
- `/mcp` exige une clé partagée avec `ebank-bot` (`CREDIT_MCP_KEY`). **La valeur par défaut, `cle-mcp-dev`, est publique : elle sert seulement au développement local.** Pour un autre usage, définir la même variable d'environnement `CREDIT_MCP_KEY` pour `credit-service` et `ebank-bot`.

## Sécurité du chatbot

L'agent choisit ses outils selon l'utilisateur, identifié par le JWT ou par l'association Telegram :

| Utilisateur | Outils donnés au LLM |
| --- | --- |
| Client | `monProfil` et `mesComptes`, sans paramètre : seulement ses données |
| Conseiller | Tous les outils de `customer-service` et `ebank-service` |
| Compte Telegram non associé, Discord | Aucun |

La protection est dans le code et non dans le prompt : si le LLM demande un outil qu'il n'a pas reçu, l'appel échoue. L'historique est aussi séparé par utilisateur.

## Démarrage

Démarrer Discovery, Customer, Ebank, **Credit**, Gateway, puis Ebank Bot en dernier. Les données H2 et les associations Telegram sont effacées quand `credit-service` redémarre.

## Résultats

Scénario complet, testé avec Keycloak, Angular et Telegram. Les cinq services dans Eureka :

![Services dans Eureka](docs/images/credit-eureka.png)

### Deux dépôts par le même client

`client1` dépose une demande depuis Angular et une autre depuis Telegram. Une demande interrompue ne crée rien.

| Telegram : association et dépôt confirmé | Telegram : demande interrompue |
| --- | --- |
| <img src="docs/images/credit-telegram-depot.png" alt="Dépôt d'un crédit dans Telegram" width="320"> | <img src="docs/images/credit-telegram-interrompu.png" alt="Demande interrompue avant confirmation" width="320"> |

Les deux demandes apparaissent dans son espace :

![Les deux demandes de client1](docs/images/credit-deux-demandes.png)

### Décision du conseiller

`conseiller1` voit les deux canaux et doit écrire un motif pour décider :

![Espace conseiller](docs/images/credit-conseiller.png)

Le client voit la décision et le motif :

![Décision visible par le client](docs/images/credit-decision-client.png)

### Accès interdits

`client2` ne voit pas les demandes de `client1` et ne peut pas ouvrir l'espace conseiller :

![Aucune demande pour client2](docs/images/credit-client2-vide.png)

![Accès refusé](docs/images/credit-acces-interdit.png)

Le chatbot refuse de donner les comptes d'un autre client :

<img src="docs/images/credit-chatbot-protege.png" alt="Le chatbot refuse les comptes du client 2" width="320">

---

# Projet Ebank — Partie groupe : Kafka et Spring Batch

## Description

Chaque débit ou crédit d'un compte publie un événement dans **Kafka**. `data-analytics-service` calcule les statistiques avec **Kafka Streams** et les envoie en temps réel au conseiller. `releves-service` produit les relevés mensuels avec un job **Spring Batch**, téléchargeables en CSV par le conseiller et par le client.

## Architecture

```
Angular ──► Gateway (JWT) ──► ebank-service ──(operations-topic)──► Kafka ──► data-analytics-service (Kafka Streams) ──(SSE)──► Angular
                          └─► releves-service ──(OpenFeign)──► ebank-service + customer-service
```

| Module | Rôle | Port |
| --- | --- | ---: |
| `kafka/docker-compose.yml` | Kafka en mode KRaft (sans Zookeeper) | 9092 |
| `ebank-service` | + opérations (débit, crédit, virement) et producteur Kafka | 8057 |
| `data-analytics-service` | Kafka Streams, statistiques en temps réel (SSE) | 8060 |
| `releves-service` | Job Spring Batch, relevés mensuels et export CSV | 8061 |

## Kafka

- **Topic :** `operations-topic`, 3 partitions. La clé du message est l'id du compte : les opérations d'un compte restent dans l'ordre.
- **Événement :** `OperationEvent(operationId, accountId, customerId, type, amount, balanceAfter, description, date)`, en JSON.
- **Producteur après le commit :** `OperationService` publie un événement Spring. `OperationEventPublisher` l'envoie à Kafka avec `@TransactionalEventListener(phase = AFTER_COMMIT)`. Si la transaction est annulée (ex. virement vers un compte inexistant), rien n'est envoyé.
- **Kafka Streams :** `OperationsTopology` lit le topic et remplit 4 state stores :

| State store | Calcul |
| --- | --- |
| `totaux-par-compte` | débits et crédits de chaque compte (nombre, total, dernier solde) |
| `totaux-par-compte-et-jour` | même calcul par fenêtre d'un jour : totaux sur une période |
| `stats-globales` | chiffres de la banque et 10 dernières opérations |
| `operations-par-minute` | nombre d'opérations par fenêtre d'une minute |

Les stores sont sauvegardés dans Kafka (changelog) : les statistiques sont restaurées au redémarrage. L'API les lit avec les *interactive queries*.
- **Temps réel :** `/analytics/stream` envoie les statistiques toutes les secondes en Server-Sent Events. `EventSource` ne peut pas envoyer le JWT : Angular lit le flux avec `fetch` et l'en-tête `Authorization`.

## Spring Batch

Le job `releveJob` reçoit un **mois** en paramètre (ex. `2026-12`). Son étape `releveStep` traite les comptes par paquets de 5 :

- **Reader :** la liste des comptes, lue dans `ebank-service` avec OpenFeign.
- **Processor :** les opérations du mois, le solde initial, les totaux, le solde final et le CSV. Il retourne `null` pour un compte **sans opération** ce mois-ci : Spring Batch l'ignore (compté dans `comptesSansOperation`).
- **Writer :** enregistre les relevés. Un relevé est **unique par compte et par mois** (contrainte `uk_releve_compte_mois`) : si le job est relancé pour le même mois, le relevé existant est mis à jour, sans doublon.

Le job se lance depuis Angular (conseiller), ou automatiquement le 1er de chaque mois à 2 h pour le mois précédent (`@Scheduled`).

## API

| Méthode | URL (via la Gateway) | Rôle |
| --- | --- | --- |
| POST | `/ebank-service/accounts/{id}/credit` et `/debit` | CONSEILLER |
| POST | `/ebank-service/accounts/{id}/transfer` | CONSEILLER |
| GET | `/ebank-service/accounts/{id}/operations` | CONSEILLER |
| GET | `/data-analytics-service/analytics/stats` et `/stream` | CONSEILLER |
| GET | `/data-analytics-service/analytics/comptes?debut=2027-01-01&fin=2027-01-31` | CONSEILLER |
| POST | `/releves-service/releves/generate?mois=2026-12` | CONSEILLER |
| GET | `/releves-service/releves` | CONSEILLER (tous), CLIENT (les siens) |
| GET | `/releves-service/releves/{id}/download` | CONSEILLER, CLIENT propriétaire |

`releves-service` vérifie lui-même le JWT : un client ne voit et ne télécharge que ses relevés (attribut `customerId` de Keycloak).

## Pages Angular

- **Statistiques** (conseiller) : compteurs, montants, opérations par minute et dernières opérations, mis à jour en direct ; **totaux des débits et crédits par compte**, sur toute la période ou entre deux dates. Un formulaire enregistre un débit ou un crédit : l'effet est visible en une seconde.
- **Relevés** (conseiller) : choix du mois, bouton « Générer (Spring Batch) » et téléchargement CSV.
- **Mes relevés** (client) : les relevés de ses comptes seulement.

## Résultats des tests

| Test | Résultat |
| --- | --- |
| 3 opérations + 1 virement vers un compte inexistant | 404, 3 événements seulement dans Kafka (rollback = pas d'événement) |
| Totaux par compte, aujourd'hui / juin 2026 | 2 comptes / liste vide |
| Job `2026-12`, puis relancé | 15 relevés, toujours 15 (aucun doublon) |
| Job `2027-01` | 2 relevés, 13 comptes sans opération ignorés |
| Mois futur ou invalide | 400 avec un message clair |
| `client1` | 7 relevés, tous du client 1 |

## Démarrage

1. Kafka : `docker compose up -d` dans `kafka/`. Keycloak : `docker compose up -d` dans `keycloak/`.
2. Dans IntelliJ : Discovery, Customer, Ebank, Credit, **DataAnalytics**, **Releves**, Gateway, puis Ebank Bot.
3. Angular : `npm start` dans `angular-front`, puis http://localhost:4200.

Les relevés sont en mémoire (H2) : ils sont effacés quand `releves-service` redémarre. Les événements et les statistiques restent dans Kafka.
