# Architecture du Système — Rivage Banque

> Ce document décrit l’architecture technique, les choix de conception et les flux de données de **Rivage Banque**.

---

## 1. Vue d'ensemble (High-Level Design)

Le réacteur Maven contient six services exécutables et la bibliothèque `bank-common`. Nginx sert le frontend et transmet `/api/**` à Spring Cloud Gateway WebFlux. Gateway résout les trois services fonctionnels avec Spring Cloud LoadBalancer et Eureka. Config Server charge les profils de son classpath en mode `native`.

```mermaid
flowchart LR
    Browser["React dans le navigateur"] --> Web["Nginx"]
    Web -->|"/api/**"| Gateway["Gateway WebFlux"]
    Gateway -.->|"Découverte"| Eureka["Eureka"]
    Config["Spring Cloud Config"] -.->|"Paramètres"| Gateway
    Gateway --> B["Bénéficiaires"]
    Gateway --> T["Virements"]
    Gateway --> A["Assistant"]
    Config -.->|"Paramètres"| B & T & A
    B & T & A -.->|"Enregistrement"| Eureka
    T -->|"Vérifie le bénéficiaire via Eureka"| B
    A -->|"MCP Streamable HTTP"| B & T
    A -.->|"Classification facultative"| L["Ollama"]
    B <-->|"Commandes et événements"| Axon["Axon Server"]
    T <-->|"Commandes et événements"| Axon
    B --> HB[("H2 bénéficiaires")]
    T --> HT[("H2 virements")]
```

---

## 2. Composants Principaux

| Composant | Technologie | Rôle & Responsabilités |
| :--- | :--- | :--- |
| **Client / Frontend** | React, Vite, Nginx | Saisie, affichage des projections et appels HTTP vers la passerelle |
| **API Gateway / Backend** | Spring Cloud Gateway WebFlux | Routage réactif et résolution des instances via Eureka |
| **Services métier** | Spring Boot, Axon Framework | Validation des commandes, agrégats, projections et outils MCP en lecture |
| **Module IA / Agent** | Spring AI, SDK MCP, Ollama facultatif | Classement de l’intention, consultation des outils MCP et restitution |
| **Persistance & messagerie** | Axon Server, H2 | Routage des commandes, stockage des événements, vues de lecture et jetons de suivi |

| Module Maven | Responsabilité | Port conteneur |
| --- | --- | ---: |
| `discovery-service` | Registre Eureka | 8761 |
| `config-service` | Configuration commune, routes, Axon, H2 et MCP | 8888 |
| `gateway-service` | Routage réactif vers `lb://beneficiary-service`, `lb://transfer-service` et `lb://chat-bot-service` | 8080 |
| `beneficiary-service` | Commande d’enregistrement, projection H2, outil MCP bénéficiaires | 8081 |
| `transfer-service` | Commandes de création et de transition, projection H2, outil MCP virements | 8082 |
| `chat-bot-service` | Classification d’intention, lecture MCP et mise en forme | 8083 |
| `bank-common` | Validation du RIB, réponses d’erreur, configuration des projections | Bibliothèque |

---

## 3. Flux de données (Data Workflow)

Le parcours de création d’un virement traverse la passerelle, les services métier et le magasin d’événements.

```mermaid
sequenceDiagram
    autonumber
    actor User as Utilisateur
    participant UI as React / Nginx
    participant API as Gateway WebFlux
    participant T as Service virements
    participant B as Service bénéficiaires
    participant AX as Axon Server
    participant DB as Projection H2

    User->>UI: Saisit un virement
    UI->>API: POST /api/transfers
    API->>T: Transmet la requête à l’instance découverte
    T->>B: Vérifie le bénéficiaire par GET
    B-->>T: Bénéficiaire projeté
    T->>AX: Envoie CreateTransfer
    AX->>T: Route la commande à l’agrégat
    T->>AX: Applique TransferCreated après validation
    par Réponse de la commande
        T-->>API: 202 Accepted et Location
        API-->>UI: Identifiant du virement
    and Projection asynchrone
        AX-->>T: Diffuse TransferCreated
        T->>DB: Matérialise le virement PENDING
    end
    UI->>API: GET /api/transfers/{id}
    API->>T: Demande la vue courante
    T->>DB: Lit la projection
    T-->>API: Vue du virement
    API-->>UI: 200 OK
    UI-->>User: Affiche le virement
```

Axon reconstitue l’état de l’agrégat lors d’une transition. L’agrégat valide la demande avant d’ajouter un événement. Le processeur de suivi peut reprendre une projection qui échoue. Après le `202 Accepted`, le frontend attend la visibilité de la projection avant de confirmer l’affichage.

### Lecture via MCP

`McpBankReader` ouvre une session Streamable HTTP vers le service requis, l’initialise et appelle l’outil nommé. `list_beneficiaries` renvoie les identifiants, les noms et les types de personne. `list_transfers` renvoie les identifiants, les montants, les dates, les types et les états. Le résultat structuré ne contient ni RIB ni motif de virement. L’assistant affiche les noms des outils effectivement consultés. [Spécification MCP](https://modelcontextprotocol.io/specification/2025-06-18/basic/transports)

---

## 4. Modèle de données & Stockage

- **Bases relationnelles.** Chaque service métier écrit sa vue de lecture et ses jetons de suivi dans sa propre base H2.
- **Event Store.** Axon Server conserve les événements par identifiant d’agrégat. Un test local a reconstruit cinq vues de virements à l’identique sur une base H2 vierge.
- **Conservation.** Les données Axon et H2 sont stockées dans des volumes Compose persistants.

### Diagramme de classes global

```mermaid
classDiagram
    class BeneficiaryAggregate {
        UUID id
        RegisterBeneficiary
        BeneficiaryRegistered
    }
    class BeneficiaryView {
        UUID id
        String firstName
        String lastName
        String rib
        PersonType personType
    }
    class TransferAggregate {
        UUID id
        TransferStatus status
        CreateTransfer
        ChangeStatus
    }
    class TransferView {
        UUID id
        UUID beneficiaryId
        String sourceRib
        BigDecimal amount
        String description
        Instant date
        Instant updatedAt
        TransferType type
        TransferStatus status
    }
    class BeneficiaryProjection
    class TransferProjection
    class BeneficiaryTools
    class TransferTools
    class McpBankReader
    class AssistantService
    BeneficiaryAggregate ..> BeneficiaryProjection : événement BeneficiaryRegistered
    BeneficiaryProjection --> BeneficiaryView : matérialise
    TransferAggregate ..> TransferProjection : TransferCreated / TransferStatusChanged
    TransferProjection --> TransferView : matérialise
    BeneficiaryView "1" <-- "0..*" TransferView : référence beneficiaryId
    BeneficiaryTools --> BeneficiaryProjection : lecture
    TransferTools --> TransferProjection : lecture
    McpBankReader ..> BeneficiaryTools : MCP
    McpBankReader ..> TransferTools : MCP
    AssistantService --> McpBankReader
```

La référence entre les vues est logique. Chaque service possède sa base H2 et le service de virements vérifie l’UUID auprès du service de bénéficiaires avant d’envoyer sa commande.

Le RIB comporte 24 chiffres. La clé est comprise entre 01 et 97 et le nombre complet doit être divisible par 97. La simulation contrôle la structure sans consulter de registre bancaire. Le compte source de démonstration couvre chaque opération jusqu’à 5 000 DH. Il s’agit d’une vérification par commande sans mouvement de fonds entre comptes.

Le virement naît `PENDING`. Les transitions autorisées sont `PENDING → EXECUTED`, `PENDING → REJECTED` et `PENDING → CANCELED`. Les trois états cibles sont terminaux. Les virements normaux et instantanés suivent les mêmes règles dans ce POC.

---

## 5. Sécurité & Déploiement

- **Authentification en démonstration.** L’application locale utilise des données fictives et l’API de démonstration est accessible sans authentification applicative.
- **Conteneurisation.** `compose.yml` orchestre huit conteneurs. Web, Eureka et Axon sont liés à la boucle locale. Les API internes, MCP et le port gRPC d’Axon restent sur le réseau Compose.
- **CI/CD.** GitHub Actions compile, teste et déploie une pile temporaire pour le scénario HTTP. Le déploiement persistant se déclenche depuis `main` avec le runner privé `rivage-deploy`. [Workflow](../.github/workflows/delivery.yml)

### Proposition de sécurité

Le déploiement actuel utilise des données fictives. Les trois ports hôte sont liés à la boucle locale. Pour une mise en production, le traitement bancaire et l’assistant demandent les contrôles suivants.

| Contrôle | Application proposée |
| --- | --- |
| Identité | Keycloak comme fournisseur OIDC. Flux Authorization Code avec PKCE, MFA selon le risque et jetons d’accès courts. Gateway et services valident la signature, l’émetteur, l’audience et l’expiration. |
| Autorisation | Limiter les lectures et créations au propriétaire du compte à partir du `sub` validé. Réserver les changements d’état au service d’exécution ou au rôle opérateur autorisé. Tester un UUID appartenant à un autre client, même quand le jeton est valide. |
| Communications | TLS côté client, mTLS et identités courtes pour les appels internes, y compris MCP, Eureka et Config. Activer TLS et le contrôle d’accès Axon. Segmenter les accès via des règles réseau nominatives et conserver RIB, clés et secrets hors des journaux. |
| Assistant | Propager un jeton délégué à audience et portées de lecture restreintes. Contrôler la propriété de chaque ligne dans les outils, valider l’origine HTTP et exposer uniquement la projection filtrée. Limiter le débit et journaliser les appels sans contenu sensible. |
| Audit et données | Corréler commandes, événements et transitions par identifiant de trace. Chiffrer et sauvegarder l’Event Store avec des accès restreints. Protéger la clé de chiffrement et gérer la rétention selon les obligations du système cible. |

Références techniques. [OAuth 2.0 Security BCP](https://www.rfc-editor.org/rfc/rfc9700.html) · [OAuth mTLS](https://www.rfc-editor.org/rfc/rfc8705.html) · [Configuration Docker Axon Server](https://docs.axoniq.io/axon-server-installation/developer/docker-compose/)

---

[Retour au README principal](../README.md)
