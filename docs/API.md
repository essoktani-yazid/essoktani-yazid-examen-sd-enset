# Référence API — Rivage Banque

> Documentation des principaux endpoints exposés par la passerelle.

- **URL de base (Développement)** `http://127.0.0.1:8090/api`
- **Format d’échange** `application/json`, avec `application/problem+json` pour les erreurs structurées

---

## Authentification

L’API de démonstration est accessible localement sans authentification applicative. Le POC utilise des données fictives. [Proposition de sécurité](ARCHITECTURE.md#proposition-de-sécurité)

---

## Endpoints Principaux

### 1. Enregistrer un bénéficiaire

Valide le RIB et transmet la commande d’enregistrement.

- **URL** `/beneficiaries`
- **Méthode** `POST`

#### Corps de la requête (Request Body)

```json
{
  "firstName": "Salma",
  "lastName": "Amrani",
  "rib": "123456789012345678901234",
  "personType": "INDIVIDUAL"
}
```

`personType` accepte `INDIVIDUAL` et `LEGAL_ENTITY`.

#### Réponse de succès (`202 Accepted`)

```json
{
  "id": "a689008a-798a-460f-9831-a77fe94952ce"
}
```

L’en-tête `Location` indique `/api/beneficiaries/{id}`. La ressource devient lisible après la mise à jour asynchrone de la projection.

---

### 2. Consulter les bénéficiaires et les virements

Lit les projections H2. Les virements sont triés par date décroissante.

| Méthode et chemin relatifs à la base | Réponse de succès |
| :--- | :--- |
| `GET /beneficiaries` | `200 OK`, tableau des bénéficiaires |
| `GET /beneficiaries/{id}` | `200 OK`, un bénéficiaire |
| `GET /transfers` | `200 OK`, tableau des virements |
| `GET /transfers/{id}` | `200 OK`, un virement |

Le paramètre `id` est un UUID. Après une création, le premier GET peut renvoyer `404` tant que l’événement attend sa projection. Les dates de virement `date` et `updatedAt` sont au format ISO 8601.

---

### 3. Créer un virement

Vérifie le bénéficiaire, le montant et le solde de démonstration avant d’accepter la commande.

- **URL** `/transfers`
- **Méthode** `POST`

#### Corps de la requête (Request Body)

```json
{
  "beneficiaryId": "a689008a-798a-460f-9831-a77fe94952ce",
  "sourceRib": "123456789012345678901428",
  "amount": 275.00,
  "description": "Virement de démonstration",
  "type": "INSTANT"
}
```

Remplacez `beneficiaryId` par l’identifiant obtenu à la création. Les types sont `NORMAL` et `INSTANT`. Le montant est strictement supérieur à 100 DH et comporte au plus deux décimales. Le virement naît à la date serveur dans l’état `PENDING`.

#### Réponse de succès (`202 Accepted`)

Le corps contient `id` et l’en-tête `Location` indique `/api/transfers/{id}`.

---

### 4. Changer l’état d’un virement

Applique une transition depuis `PENDING` vers `EXECUTED`, `REJECTED` ou `CANCELED`. Chacun des états de destination est définitif.

- **URL** `/transfers/{id}/status`
- **Méthode** `PATCH`

#### Corps de la requête (Request Body)

```json
{
  "status": "EXECUTED"
}
```

#### Réponse de succès (`202 Accepted`)

Le corps contient l’identifiant du virement. Consultez `/api/transfers/{id}` après projection pour obtenir le nouvel état.

---

### 5. Interroger l’assistant

Lit les données de démonstration via les outils MCP des services métier.

- **URL** `/chat`
- **Méthode** `POST`

#### Corps de la requête (Request Body)

```json
{
  "message": "Quels sont les virements en attente ?"
}
```

`message` accepte jusqu’à 500 caractères.

#### Réponse de succès (`200 OK`)

Le texte dépend de la projection courante.

```json
{
  "answer": "1 virement trouvé.\n• 150,00 DH · en attente",
  "sources": ["list_transfers"],
  "mode": "MCP"
}
```

Les modes sont `MCP` pour une intention reconnue localement, `OLLAMA_MCP` pour une intention classée par Ollama et `HELP` pour une demande non reconnue. Les serveurs métier hébergent les outils sur leur endpoint interne `/mcp`.

---

## Codes de statut et d'erreurs

| Code HTTP | Signification | Description |
| :--- | :--- | :--- |
| `200 OK` | Succès | Consultation terminée |
| `202 Accepted` | Commande acceptée | La projection peut encore être en cours |
| `400 Bad Request` | Requête invalide | JSON illisible ou champs invalides |
| `404 Not Found` | Introuvable | Ressource absente de la projection |
| `409 Conflict` | Transition refusée | Code `INVALID_TRANSITION` |
| `422 Unprocessable Entity` | Règle métier violée | RIB invalide, montant insuffisant, solde insuffisant ou bénéficiaire introuvable |
| `503 Service Unavailable` | Service indisponible | Commande, service métier ou source MCP inaccessible |

---

[Retour au README principal](../README.md)
