<div align="center">
  <img alt="Rivage Banque" src="https://capsule-render.vercel.app/api?type=waving&amp;color=00B4D8&amp;height=150&amp;section=header&amp;text=Rivage%20Banque&amp;fontSize=50&amp;fontAlignY=35&amp;fontColor=ffffff" width="100%" />

  <img src="https://readme-typing-svg.herokuapp.com?font=JetBrains+Mono&amp;weight=700&amp;size=20&amp;duration=3000&amp;pause=1000&amp;color=00B4D8&amp;center=true&amp;vCenter=true&amp;width=600&amp;lines=Gestion+des+b%C3%A9n%C3%A9ficiaires+et+virements;CQRS+%26+Event+Sourcing;Assistant+en+lecture+via+MCP" alt="Gestion des bénéficiaires et des virements, CQRS et assistant MCP" />

  <br/>

  <p>
    <img src="https://img.shields.io/badge/version-1.0.0-blue?style=for-the-badge" alt="Version 1.0.0">
    <img src="https://img.shields.io/badge/Java-21-007396?style=for-the-badge" alt="Java 21">
    <img src="https://img.shields.io/badge/React-19-20232A?style=for-the-badge&amp;logo=react" alt="React 19">
  </p>
</div>

---

## À propos du projet

**Rivage Banque** est une preuve de concept bancaire réalisée pour le module Systèmes Distribués et DevOps de l’ENSET Mohammedia. L’interface permet d’enregistrer des bénéficiaires, de créer et traiter des virements, puis de consulter les données métier via un assistant MCP.

> [!NOTE]
> Les schémas du système, le diagramme de classes et la proposition de sécurité figurent dans la [documentation d’architecture](docs/ARCHITECTURE.md).

### Aperçu en action

<div align="center">
  <img src="docs/screenshots/09-vue-ensemble.png" alt="Vue d’ensemble de Rivage Banque avec les indicateurs et les quatre derniers virements" width="85%" style="border-radius: 8px;" />
  <p><em>La vue d’ensemble affiche les indicateurs du tableau de bord et les derniers virements de démonstration.</em></p>
</div>

#### Formulaires testés

<table width="100%">
  <tr>
    <td width="38%" align="center" valign="top">
      <b>Validation du RIB</b><br/><br/>
      <img src="docs/screenshots/01-rib-invalide.png" alt="Formulaire conservé après le rejet d’un RIB à clé invalide" width="100%" />
    </td>
    <td width="38%" align="center" valign="top">
      <b>Seuil du virement</b><br/><br/>
      <img src="docs/screenshots/03-seuil-virement.png" alt="Erreur métier pour un montant de 100 DH" width="100%" />
    </td>
    <td width="24%" align="center" valign="top">
      <b>Formulaire mobile</b><br/><br/>
      <img src="docs/screenshots/08-mobile.png" alt="Formulaire de virement affiché à 390 px de large" width="152" />
    </td>
  </tr>
</table>

<details>
  <summary><b>Voir les autres captures de l’application et des services</b></summary>
  <br/>

  <table width="100%">
    <tr>
      <td width="50%" align="center">
        <b>Bénéficiaires projetés</b><br/><br/>
        <img src="docs/screenshots/02-beneficiaires.png" alt="Personnes physique et morale enregistrées dans la liste des bénéficiaires" width="100%" />
      </td>
      <td width="50%" align="center">
        <b>Virements et transitions</b><br/><br/>
        <img src="docs/screenshots/04-transitions.png" alt="Virements de démonstration dans les quatre états" width="100%" />
      </td>
    </tr>
    <tr>
      <td colspan="2" align="center">
        <b>Assistant MCP</b><br/><br/>
        <img src="docs/screenshots/05-assistant-mcp.png" alt="Récapitulatif des bénéficiaires et des virements avec les deux outils MCP" width="85%" />
      </td>
    </tr>
    <tr>
      <td width="50%" align="center">
        <b>Découverte Eureka</b><br/><br/>
        <img src="docs/screenshots/06-eureka.png" alt="Instances enregistrées dans Eureka" width="100%" />
      </td>
      <td width="50%" align="center">
        <b>Event Store Axon</b><br/><br/>
        <img src="docs/screenshots/07-axon.png" alt="Événements de création et de transition enregistrés dans Axon Server" width="100%" />
      </td>
    </tr>
  </table>

</details>

[Galerie complète](docs/CAPTURES.md)

## Pourquoi utiliser ce projet ?

- **Gestion des bénéficiaires.** Le service contrôle la structure et la clé du RIB, puis projette le bénéficiaire enregistré.
- **Traitement des virements.** Axon conserve la création et les changements d’état. L’agrégat contrôle le montant, le solde fictif et les transitions.
- **Consultation en langage naturel.** L’assistant lit les projections via deux outils MCP et affiche les sources utilisées.

### Stack Technique

| Couche | Technologies |
| :--- | :--- |
| **Backend & API** | Java 21, Spring Boot 3.5.8, Spring Cloud 2025.0.1, Gateway WebFlux, Eureka et Config |
| **Frontend / UI** | React 19, Vite 7, Nginx |
| **Données & IA** | Axon Framework 4.12.1, Axon Server, H2, Spring AI 1.1.2, MCP Streamable HTTP et Ollama facultatif |
| **DevOps & Outils** | Maven, Docker, Docker Compose, GitHub Actions |

## Pour commencer

### Prérequis

- Docker avec le plugin Compose pour démarrer la pile.
- Java 21 et Maven pour compiler et tester les services hors conteneurs.
- Node.js 22.12 ou supérieur et npm pour construire et tester le frontend.
- Python 3 pour le scénario de bout en bout.

### Installation

1. **Cloner le dépôt**

   ```bash
   git clone https://github.com/essoktani-yazid/essoktani-yazid-examen-sd-enset.git
   cd essoktani-yazid-examen-sd-enset
   ```

2. **Configurer les variables d’environnement**

   Les valeurs par défaut suffisent pour la démonstration. `BANK_WEB_PORT`, `BANK_EUREKA_PORT` et `BANK_AXON_PORT` permettent de changer les ports hôte. Pour configurer le classement facultatif par Ollama, utilisez `CHAT_MODEL_PROVIDER=ollama`, `OLLAMA_MODEL` et, au besoin, `OLLAMA_URL`.

3. **Démarrer l’application**

   ```bash
   docker compose up -d --build --wait --wait-timeout 240
   docker compose ps
   ```

   | Interface | Adresse locale |
   | :--- | :--- |
   | Application web | <http://127.0.0.1:8090> |
   | Eureka | <http://127.0.0.1:18762> |
   | Axon Server | <http://127.0.0.1:18025> |

   `docker compose down` arrête la pile et conserve les volumes de données.

### Exemple d’utilisation

Enregistrez un bénéficiaire de démonstration via la passerelle API.

```bash
curl -i http://127.0.0.1:8090/api/beneficiaries \
  -H 'Content-Type: application/json' \
  --data '{"firstName":"Salma","lastName":"Amrani","rib":"123456789012345678901234","personType":"INDIVIDUAL"}'
```

Après projection, créez un virement de 275 DH pour ce bénéficiaire depuis le compte fictif `123456789012345678901428`. Traitez-le puis demandez « Fais un récapitulatif » dans l’assistant. [Référence API complète](docs/API.md)

**Vérification du projet**

```bash
mvn -B -ntp verify
npm ci --prefix frontend
npm test --prefix frontend
npm run build --prefix frontend
python3 scripts/smoke.py
```

Le scénario HTTP ajoute des données fictives et couvre le routage, les validations, les transitions concurrentes et les deux outils MCP. Le pipeline lance ces vérifications dans une pile temporaire. [Workflow GitHub Actions](.github/workflows/delivery.yml)

**Activation facultative d’Ollama**

```bash
CHAT_MODEL_PROVIDER=ollama OLLAMA_MODEL=llama3.2:3b docker compose up -d chat-bot-service
```

L’URL par défaut d’Ollama est `http://host.docker.internal:11434` depuis le conteneur. Le modèle classe la question et les réponses métier s’appuient sur les données lues par MCP.

### Structure du projet

```text
.
├── .github/workflows/      # Pipeline de validation et de déploiement
├── bank-common/            # Règles et configuration partagées
├── beneficiary-service/   # Bénéficiaires, projection et outil MCP
├── chat-bot-service/      # Assistant et client MCP
├── config-service/        # Configuration centralisée
├── discovery-service/     # Registre Eureka
├── gateway-service/       # Passerelle WebFlux
├── transfer-service/      # Virements, projection et outil MCP
├── docs/
│   ├── screenshots/       # Images des tests
│   ├── API.md             # Référence des endpoints
│   ├── ARCHITECTURE.md    # Composants, flux et sécurité
│   └── CAPTURES.md        # Galerie des tests
├── frontend/              # Application React
├── scripts/smoke.py       # Scénario de bout en bout
├── compose.yml            # Orchestration locale
└── README.md
```

## Aide et Support

- **Documentation technique** [Architecture](docs/ARCHITECTURE.md) · [API](docs/API.md) · [Captures](docs/CAPTURES.md)
- **Contact** [Portfolio de l’auteur](https://www.essoktani.tech/)

## Contribuer

1. Créez une branche de fonctionnalité.
2. Exécutez les vérifications Java, React et HTTP.
3. Regroupez les modifications en commits cohérents.
4. Ouvrez une pull request vers `main`.

## Auteur

<div align="center">

**Yazid ESSOKTANI**<br/>
*Master SDIA, ENSET Mohammedia*

[![Portfolio](https://img.shields.io/badge/Portfolio-Web-00B4D8?style=for-the-badge)](https://www.essoktani.tech/)
[![GitHub](https://img.shields.io/badge/GitHub-Profil-181717?style=for-the-badge&amp;logo=github&amp;logoColor=white)](https://github.com/essoktani-yazid)

</div>

---

## Licence

Le projet est distribué sous la licence MIT. [Texte de la licence](LICENSE)
