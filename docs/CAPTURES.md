# Captures des tests — Rivage Banque

> Captures réalisées le 7 décembre 2026 sur la pile Compose de démonstration, avec des données fictives.

---

## 1. Pages de l’application

### Vue d’ensemble

![Tableau de bord avec les compteurs, le montant exécuté et les quatre dernières opérations](screenshots/09-vue-ensemble.png)

Le tableau de bord affiche deux bénéficiaires, un virement en attente et 275 DH exécutés.

### Bénéficiaires

![Liste des bénéficiaires avec une personne physique et une personne morale](screenshots/02-beneficiaires.png)

Les bénéficiaires apparaissent dans la liste après projection des événements.

### Virements

![Liste de virements normaux et instantanés dans les quatre états](screenshots/04-transitions.png)

Les opérations de démonstration couvrent les états en attente, exécuté, rejeté et annulé.

### Assistant MCP

![Réponse de l’assistant avec les deux sources MCP, le champ de question et le bouton Envoyer](screenshots/05-assistant-mcp.png)

Le récapitulatif lit les bénéficiaires et les virements via `list_beneficiaries` et `list_transfers`.

---

## 2. Validations métier et affichage mobile

### RIB invalide

![Erreur de validation du RIB affichée dans le formulaire de bénéficiaire](screenshots/01-rib-invalide.png)

L’API répond HTTP 422 et le formulaire conserve les champs saisis.

### Virement de 100 DH

![Erreur affichée après la saisie d’un virement de 100 DH](screenshots/03-seuil-virement.png)

L’API répond HTTP 422 pour un montant égal au seuil de 100 DH.

### Formulaire à 390 px

<img src="screenshots/08-mobile.png" alt="Formulaire de virement affiché en largeur mobile" width="260" />

Les champs et les boutons de confirmation sont visibles à 390 px de large.

---

## 3. Services techniques

<details>
<summary>Afficher les captures d’Eureka et d’Axon</summary>

### Eureka

![Cinq clients enregistrés dans le registre Eureka](screenshots/06-eureka.png)

Le registre affiche les cinq services clients.

### Event Store Axon

![Table des événements de création et de transition dans Axon Server](screenshots/07-axon.png)

La recherche montre les événements enregistrés dans le contexte `default`.

</details>

---

[Retour au README principal](../README.md)
