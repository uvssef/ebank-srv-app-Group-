# Architecture du projet Ebank

## Vue globale

```mermaid
flowchart LR
    subgraph Clients
        A["Angular<br/>:4200"]
        TG["Telegram"]
    end

    KC["Keycloak<br/>:8080"]
    GW["Gateway<br/>:9999"]
    BOT["Ebank Bot<br/>agent IA :8058"]
    LLM["LLM<br/>Groq"]

    subgraph Services["Microservices métier"]
        CR["Credit Service<br/>:8059"]
        EB["Ebank Service<br/>:8057"]
        CU["Customer Service<br/>:8056"]
    end

    subgraph Prevu["Prévu : bloc de Mehdi"]
        K["Kafka"]
        AN["Data Analytics<br/>Kafka Streams"]
        RE["Relevés<br/>Spring Batch"]
    end

    EU["Eureka<br/>:8761"]

    A -->|"1. connexion OpenID Connect"| KC
    A -->|"2. REST + JWT"| GW
    KC -.->|"clé publique pour vérifier le JWT"| GW
    GW -->|REST + JWT| CR
    GW -->|REST + JWT| BOT
    GW -->|REST| EB
    GW -->|REST| CU
    TG <-->|messages| BOT
    BOT <--> LLM
    BOT ==>|"MCP + clé"| CR
    BOT ==>|MCP| EB
    BOT ==>|MCP| CU
    EB -->|OpenFeign + Resilience4J| CU
    EB -.->|événements| K
    K -.-> AN
    EB -.->|opérations du mois| RE
    Services -.->|enregistrement| EU

    classDef secu fill:#e9d8fd,stroke:#6b46c1,color:#000
    classDef metier fill:#dbeafe,stroke:#1d4ed8,color:#000
    classDef front fill:#ffedd5,stroke:#c2410c,color:#000
    classDef infra fill:#e5e7eb,stroke:#4b5563,color:#000
    classDef prevu fill:#ffffff,stroke:#9ca3af,color:#000,stroke-dasharray:5 5
    class KC secu
    class CR,EB,CU,BOT metier
    class A,TG,GW front
    class EU,LLM infra
    class K,AN,RE prevu
```

Flèche épaisse : appel MCP. Flèche simple : REST ou messages. Pointillés : infrastructure, ou partie prévue. La Gateway et Ebank Bot s'enregistrent aussi dans Eureka.

**Rôle de Keycloak :** il connecte l'utilisateur et émet un JWT signé qui contient son rôle (`CLIENT` ou `CONSEILLER`) et son `customerId`. La Gateway, `credit-service` et `ebank-bot` vérifient chacun ce JWT.

## Parcours 1 : dépôt depuis Angular

```mermaid
sequenceDiagram
    actor C as Client
    participant A as Angular
    participant K as Keycloak
    participant G as Gateway
    participant S as Credit Service

    C->>A: Se connecter
    A->>K: Redirection OpenID Connect
    C->>K: Identifiant et mot de passe
    K-->>A: JWT (rôle CLIENT, customerId 1)
    C->>A: Montant et durée
    A->>G: POST /credit-service/api/credits + JWT
    G->>G: Vérifie le JWT et le rôle
    G->>S: Même requête + JWT
    S->>S: Vérifie le JWT, lit le customerId, valide la demande
    S-->>A: 201 : référence, statut « En attente », canal ANGULAR
    A-->>C: Page « Mes demandes »
```

## Parcours 2 : dépôt depuis Telegram, via MCP

```mermaid
sequenceDiagram
    actor C as Client
    participant A as Angular
    participant B as Ebank Bot
    participant S as Credit Service

    rect rgb(243, 232, 255)
    Note over C,S: Association, une seule fois
    C->>A: Demande un code (session Keycloak)
    A->>S: POST /api/telegram/code + JWT, via la Gateway
    S-->>A: Code à usage unique, valable 5 minutes
    C->>B: /lier CODE
    B->>S: MCP associerCompteTelegram(chatId, code)
    S->>S: Enregistre chatId = customerId 1
    end

    rect rgb(219, 234, 254)
    Note over C,S: Dépôt
    C->>B: /credit, puis montant et durée
    B->>S: MCP clientAssocie(chatId)
    B-->>C: Récapitulatif, Confirmer ou Annuler
    alt Le client confirme
        C->>B: Confirmer
        B->>S: MCP deposerDemandeCredit(chatId, montant, durée, clé)
        S->>S: Retrouve le customerId avec le chatId, valide la demande
        S-->>B: Référence
        B-->>C: Référence, statut « En attente »
    else Il annule ou s'arrête
        Note over B,S: Aucun dépôt envoyé, aucune demande créée
    end
    end
```

Les deux parcours utilisent le même `credit-service` et les mêmes règles. Le `customerId` vient toujours d'une source vérifiée : le JWT ou l'association Telegram, jamais du texte écrit par le client.
