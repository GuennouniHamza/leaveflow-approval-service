# approval-service

Service d'approbation de LeaveFlow : il orchestre la validation d'une demande de congé par une **Saga à deux niveaux** (manager, puis RH au-delà d'un seuil de jours).

> Dernière mise à jour : 10/12/2026. La section « État d'avancement » dit honnêtement ce qui est fait, testé ou encore à faire.

## Place dans le flux

```
leave-service ── leave-requests (Kafka) ──► approval-service ──► employee-service (REST : manager de l'employé)
                                                  │
                          manager / RH (REST + JWT Keycloak)
                                                  │
leave-service ◄── approval-decisions (Kafka) ─────┘
```

1. leave-service publie la demande sur le topic `leave-requests`.
2. approval-service crée une saga `EN_ATTENTE_MANAGER` (le manager est lu auprès d'employee-service).
3. Le manager décide par REST. Si la demande dépasse le seuil, la saga passe en `EN_ATTENTE_RH`, sinon elle se termine.
4. La décision finale est publiée sur `approval-decisions`, leave-service met la demande à jour.

## Règles de la Saga

| État | Qui décide | Résultat |
| --- | --- | --- |
| `EN_ATTENTE_MANAGER` | le manager de l'employé (rôle `MANAGER` et `employee_id` du JWT = `managerId`) | refus : `REFUSEE` ; accord au-delà du seuil : `EN_ATTENTE_RH` ; accord sinon : `APPROUVEE` |
| `EN_ATTENTE_RH` | rôle `HR` | `APPROUVEE` ou `REFUSEE` |
| `APPROUVEE`, `REFUSEE`, `EXPIREE` | personne | toute décision renvoie 409 |

- Seuil : `saga.seuil-jours-rh` (10 par défaut). La comparaison est **stricte** : `nombreJours > seuil` passe par la RH, donc 10 jours restent au manager seul.
- Un verrou optimiste (`@Version`) protège deux décisions simultanées : la seconde est refusée.
- Les commentaires du manager et de la RH sont conservés séparément.

## API

| Méthode | Chemin | Rôles | Rôle |
| --- | --- | --- | --- |
| `POST` | `/api/sagas/{id}/decision` | `MANAGER`, `HR` | corps `{"approuvee": true, "commentaire": "..."}` |
| `GET` | `/api/sagas?leaveRequestId=` | `MANAGER`, `HR`, `ADMIN` | état d'une saga |
| `GET` | `/actuator/health` | public | santé du service |

Les erreurs sont renvoyées en JSON (RFC 9457) : 400 (corps invalide), 403, 404, 409. Les 401 sont produits par la chaîne de sécurité. Aucune trace de pile n'est exposée.

## Sécurité

Resource server OAuth2 : le JWT est validé auprès de Keycloak (realm `leaveflow`). Les rôles viennent de `realm_access.roles` (`EMPLOYEE`, `MANAGER`, `HR`, `ADMIN`). L'identité (`employee_id`) est lue dans le jeton signé, jamais dans le corps de la requête.

Comptes de dev : `employee1`, `manager1`, `hr1`, `admin1` (realm de dev, port 8180).

## Démarrer en local

Prérequis : Java 17, Maven, PostgreSQL (base `leaveflow_approval`), Kafka, Keycloak (port 8180), employee-service (port 8081).

```bash
mvn spring-boot:run
```

Le service écoute sur le port **8083**. Flyway applique les migrations au démarrage (`ddl-auto=validate`).

| Variable | Défaut |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/leaveflow_approval` |
| `DB_USER` / `DB_PASSWORD` | `leaveflow` / `leaveflow` (valeurs de dev) |
| `KAFKA_BOOTSTRAP` | `localhost:9092` |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/leaveflow` |

Valeur non surchargeable par variable pour l'instant : `employee-service.url` (en dur sur `http://localhost:8081`).

## Docker et CI

- Image : Alpine, utilisateur non-root, `HEALTHCHECK` sur `/actuator/health`.
- Pipeline GitHub Actions : build et tests, puis build de l'image **sans la publier**, scan Trivy (`CRITICAL,HIGH`, bloquant), puis push vers GHCR avec le seul tag du commit (pas de `latest`).
- Dependabot : mises à jour hebdomadaires (Maven, Docker, GitHub Actions).

## Tests

```bash
mvn clean verify
```

Aujourd'hui, la suite se limite à `contextLoads`, sur H2. Les tests unitaires de la Saga et un test Testcontainers (PostgreSQL et Kafka réels) sont prévus.

## État d'avancement

| Sujet | État |
| --- | --- |
| Flyway, configuration par variables d'environnement | fait |
| Sécurité JWT, rôles, identité tirée du jeton | fait et vérifié (401, 403) |
| Gestion d'erreurs (404, 400, 403) | fait ; 409 à vérifier par test |
| Actuator, Docker non-root, CI avec scan Trivy, Dependabot | fait, pipeline vert |
| Saga à deux niveaux | implémentée ; scénarios de test manuel prévus en fin de projet (pas encore joués) |
| Outbox transactionnelle des décisions | prévu |
| Retry et Dead Letter Topic côté consumer | prévu |
| Appel employee-service : timeouts et jeton de service | prévu |
| Expiration des sagas sans réponse | prévu |
| Tests unitaires et Testcontainers | prévu |
| OpenAPI | prévu |

## Limites connues

- **Publication Kafka hors transaction** : la décision est enregistrée en base puis envoyée à Kafka. Si Kafka est indisponible à cet instant, leave-service ne l'apprend pas. Une outbox corrigera ce point.
- Le `GET` d'une saga n'est pas limité à l'équipe du manager : un manager peut lire la saga d'un autre.
- Pas d'isolation par tenant dans la table des sagas (le `tenant_id` n'est pas stocké).
- L'URL d'employee-service est en dur et l'appel n'est ni borné par un délai ni authentifié.
- Un utilisateur `MANAGER` sans claim `employee_id` provoque une erreur 500 au lieu d'un 403.
- Les comptes et attributs Keycloak sont créés à la main : en production, ce serait le rôle d'employee-service via l'API d'administration de Keycloak.
- Une seule instance du service est prévue.
