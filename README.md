# portfolio-api

API du portfolio : **Java 21 + Spring Boot 3, compilé en natif GraalVM**, exécuté sur
**AWS Lambda** grâce à **Lambda Web Adapter**, avec **DynamoDB** (single-table design).

![ci](https://github.com/OWNER/portfolio-api/actions/workflows/ci.yml/badge.svg)
![deploy](https://github.com/OWNER/portfolio-api/actions/workflows/deploy.yml/badge.svg)

## Une image, trois environnements d'exécution

L'application est un Spring Boot **tout à fait classique** (pas d'adaptateur dans le code).
Lambda Web Adapter, ajouté dans l'image, traduit les événements Lambda en requêtes HTTP.
La même image tourne donc sans modification sur **Lambda**, **ECS Fargate** ou **Kubernetes**.

## Endpoints

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/health` | Santé (utilisé par Lambda Web Adapter et le test de fumée) |
| GET | `/missions`, `/missions/{slug}` | Missions publiées |
| GET | `/projects`, `/projects/{slug}` | Projets publiés |
| GET | `/articles`, `/articles/{slug}` | Articles publiés (le détail renvoie `{article, content}`, avec le Markdown) |
| GET | `/tags/{tag}` | Tout ce qui est publié pour une techno (tag normalisé : `Spring Boot` → `spring-boot`) |
| GET | `/cv` | Le « CV en API » : tout le parcours en un JSON |
| POST | `/contact` | Formulaire de contact (honeypot + 5 messages/jour/IP), répond 202 ou 429 |
| POST | `/stats/view` | Compteur de visites (`{"path": "/missions"}`), répond 204 |
| GET | `/admin/missions`, `/admin/projects`, `/admin/articles` | Back-office : publiés + brouillons (header `X-Admin-Key`) |
| GET/PUT/DELETE | `/admin/missions/{slug}`, `/admin/projects/{slug}`, `/admin/articles/{slug}` | Lecture, création/mise à jour, suppression |
| GET | `/admin/messages?status=NEW` | Messages reçus (`NEW`, `READ` ou `ARCHIVED`) |
| PATCH | `/admin/messages/{id}` | Change le statut : `{"status": "READ"}` |

## Modèle de données (table unique)

| Élément | PK | SK | GSI1PK | GSI1SK |
|---|---|---|---|---|
| Mission | `MISSION#<slug>` | `META` | `MISSION` ou `MISSION#DRAFT` | `<AAAA-MM>#<slug>` |
| Projet | `PROJECT#<slug>` | `META` | `PROJECT` ou `PROJECT#DRAFT` | `<AAAA-MM>#<slug>` |
| Article | `ARTICLE#<slug>` | `META` | `ARTICLE` ou `ARTICLE#DRAFT` | `<AAAA-MM-JJ>#<slug>` |
| Techno | `TAG#<techno>` | `<TYPE>#<slug>` | | |
| Message | `MESSAGE#<id>` | `META` | `MESSAGE#NEW`, `MESSAGE#READ` ou `MESSAGE#ARCHIVED` | `<horodatage>` |
| Visites | `STATS#<jour>` | `PAGE#<chemin>` | | |
| Quota | `QUOTA#<jour>` | `CONTACT#<ip hachée>` | | |

Le document complet est stocké en JSON (attribut `data`) ; le texte des articles est dans S3
(`articles/<slug>.md`). Les quotas portent un attribut `ttl` : DynamoDB les supprime tout seul.
Les éléments « techno » n'existent que pour les documents publiés.

## Lancer en local

Prérequis : Java 21, Maven, Docker.

```bash
docker compose up -d                                   # DynamoDB Local
mvn spring-boot:run -Dspring-boot.run.profiles=local   # crée la table + des exemples
curl http://localhost:8080/missions
curl -H "X-Admin-Key: local-admin-key" http://localhost:8080/admin/messages
```

Tests : `mvn verify` (rapport de couverture dans `target/site/jacoco`).

Compilation native en local (GraalVM 21 requis) : `mvn -Pnative native:compile`.

## Pipelines

| Workflow | Quand | Étapes |
|---|---|---|
| `ci.yml` | pull request, push hors `main` | build, tests, couverture JaCoCo |
| `deploy.yml` | push sur `main` (ou manuel) | tests → binaire natif → image → ECR → scan (bloque si critique) → dev → test de fumée → **validation** → prod → test de fumée |

Le déploiement (`scripts/deploy-lambda.sh`) publie une **version** Lambda, bascule l'alias
`live`, teste `/health`, et **revient automatiquement** sur la version précédente en cas d'échec.

### Variables GitHub

| Où | Variable | Valeur (sorties de portfolio-infra) |
|---|---|---|
| Repo | `AWS_REGION` | `eu-west-3` |
| Repo | `AWS_ROLE_ARN` | `github_role_arns.api` du bootstrap |
| Repo | `ECR_REPOSITORY` | `portfolio-api` |
| Environnement `dev` | `LAMBDA_NAME`, `API_URL` | sorties de `live/dev/api` |
| Environnement `prod` | `LAMBDA_NAME`, `API_URL` | sorties de `live/prod/api` |

**Premier déploiement** : la Lambda n'existe pas encore (ou `LAMBDA_NAME` n'est pas encore
renseignée), le pipeline pousse seulement l'image.
Le tag de l'image (12 premiers caractères du commit) est affiché dans le résumé du job :
reporte-le dans `initial_image_tag` de portfolio-infra.
