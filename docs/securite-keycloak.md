# Sécurité Keycloak et pages Angular (bloc de Lamine Youssef)

## Principe

1. L'utilisateur clique sur « Se connecter » : Angular l'envoie sur la page de Keycloak.
2. Keycloak vérifie le mot de passe et renvoie un JWT signé. Angular ne voit jamais le mot de passe.
3. L'intercepteur Angular ajoute `Authorization: Bearer <JWT>` à chaque requête vers la Gateway.
4. La Gateway vérifie la signature, l'expiration et l'émetteur du JWT, puis le rôle.
5. Pas de token valide : **401**. Token valide mais mauvais rôle : **403**.
6. La Gateway transmet le même JWT au microservice, qui y lit le `customerId`.

## Démarrage

```bash
cd keycloak
docker compose up -d
```

Console : `http://localhost:8080`. Le realm `ebank` est importé au premier démarrage.
Comptes de démo (développement local uniquement) : `client1` (customerId 1), `client2` (customerId 2)
et `conseiller1`. Leurs mots de passe sont dans `keycloak/import/ebank-realm.json`.

## Informations pour l'équipe

| Élément | Valeur |
| --- | --- |
| Issuer | `http://localhost:8080/realms/ebank` |
| Client Angular | `angular-front` (public, PKCE) |
| Rôles | claim `realm_access.roles` : `CLIENT`, `CONSEILLER` |
| Numéro du client | claim `customerId` (nombre), absent pour un conseiller |

**Important :** la Gateway refuse toute API qui n'a pas de règle. Pour chaque nouvelle API,
ajouter une ligne dans `SecurityConfig` (statistiques et relevés de Mehdi, par exemple).

### Contrat proposé à Adam

| Méthode | URL via la Gateway | Rôle |
| --- | --- | --- |
| POST | `/credit-service/credits` | CLIENT |
| GET | `/credit-service/credits/mes-demandes` | CLIENT |
| GET | `/credit-service/credits` | CONSEILLER |
| PUT | `/credit-service/credits/{id}/accepter` | CONSEILLER |
| PUT | `/credit-service/credits/{id}/refuser` | CONSEILLER |
| POST | `/ebank-bot/telegram/code` | CLIENT |

Corps envoyé pour une demande :

```json
{ "montant": 50000, "dureeMois": 48, "motif": "Achat voiture" }
```

Réponse :

```json
{
  "id": 1, "customerId": 1, "montant": 50000, "dureeMois": 48, "motif": "Achat voiture",
  "statut": "EN_ATTENTE", "dateDemande": "2026-12-30T10:00:00"
}
```

Statuts : `EN_ATTENTE`, `ACCEPTEE`, `REFUSEE`. Réponse de `/telegram/code` : `{ "code": "..." }`.

Le `customerId` doit être lu dans le JWT, jamais dans le corps de la requête : sinon un client
pourrait agir à la place d'un autre.

Quand ces API sont prêtes, mettre `USE_FAKE_CREDITS` et `USE_FAKE_TELEGRAM` à `false` dans
`angular-front/src/app/app.settings.ts`.

## Tests des accès interdits

`gateway-service/src/test/java/org/example/gatewayservice/security/SecurityConfigTests.java`
vérifie les 401, les 403 et les accès autorisés, sans Keycloak ni les autres services.

## Limites connues

- Les ports 8056, 8057 et 8058 restent ouverts sans token : seule la Gateway est protégée.
- Le chatbot utilise des outils qui lisent les données de tous les clients. Un client connecté peut
  donc demander les comptes d'un autre : à corriger côté chatbot en filtrant par `customerId`.
