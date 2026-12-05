# Architecture Web Distribuée — Projet Microservices

Implémentation des ateliers **Eureka Server** (Partie 1), **Observabilité avec Spring Boot Actuator**
(Partie 2), **Implementation_API_Gateway** (Partie 3) et **Communication entre microservices**
(Partie 4 : OpenFeign + RabbitMQ).

## Architecture

| Microservice | Technologie | Port | Nom Eureka | Observations |
|---|---|---:|---|---|
| API Gateway | Spring Boot + Spring Cloud Gateway | 8086 | `GATEWAY` | Entrée unique, Swagger agrégé, Circuit Breaker |
| Eureka Server | Spring Boot | 8761 | `EUREKA` | Dashboard : http://localhost:8761 |
| Candidat | Spring Boot + H2 | 8081 | `CANDIDAT` | Actuator + client OpenFeign vers Job + consumer RabbitMQ |
| Job | Spring Boot + MySQL | 8082 | `JOB` | Actuator + `JobCustomHealthIndicator`, producteur RabbitMQ |
| Candidature | Spring Boot + MySQL | 8085 | `CANDIDATURE` | Actuator `/actuator/health`, `/info` |
| Meeting | Node.js / Express | 8083 | `MEETING` | `eureka-js-client`, `/health`, `/info` |
| Notification | Python / FastAPI | 8084 | `NOTIFICATION` | `py-eureka-client`, `/health`, `/info` |

## Securite (atelier Keycloak)

Tous les microservices sont securises en **OAuth2 Resource Server (JWT)** avec **Keycloak**.

### Atelier 1 - Securisation des microservices (realm `Job_Board_Realm`)
- Realm : `Job_Board_Realm`
- Client : `candidat-service` (Direct Access Grants active pour les tests Postman)
- Roles : `admin`, `user` (mappes vers `ROLE_admin` / `ROLE_user`)
- Utilisateurs de test : `Ahmed` (admin) / `Amine` (user)
- Config (chaque service) : `spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8080/realms/Job_Board_Realm/protocol/openid-connect/certs`
- Regles d'acces : public = `/actuator/**`, `/swagger-ui/**`, `/v3/api-docs/**`, `/eureka/**` ; lecture = `admin`/`user` ; ecriture = `admin`.

Obtenir un token (Postman, Direct Access Grant) :
`POST http://localhost:8080/realms/Job_Board_Realm/protocol/openid-connect/token`
body (x-www-form-urlencoded) : `grant_type=password`, `client_id=candidat-service`, `username=Ahmed`, `password=<motdepasse>`

### Atelier 2 - Securisation de l'API Gateway (realm `JobBoardKeycloack`)
L'API Gateway joue le role d'**OAuth2 Resource Server** : elle valide les tokens JWT emis par Keycloak avant d'autoriser l'acces aux microservices.
- Realm : `JobBoardKeycloack` (ou le realm de votre choix)
- Client : `gateway` (Root/Home/Admin URL : `http://localhost:8093` = port du Gateway dans l'atelier ; dans ce projet le Gateway ecoute sur `8086`)
- Config gateway (`application.properties`) : `spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:<port-keycloak>/realms/JobBoardKeycloack`
- `SecurityConfig` (WebFlux) : CSRF desactive, `/eureka/**` (et actuator/swagger) en `permitAll()`, le reste `authenticated()` + `oauth2ResourceServer().jwt()`.

Obtenir un token (Postman, Client Credentials) : `Authorization` -> `OAuth 2.0`, Grant type `Client Credentials`, Access Token URL = `token_endpoint` du realm (Realm Settings -> Endpoints -> OpenID Endpoint Configuration), Client ID = `gateway`, Client Secret (onglet Credentials du client). Puis `GET http://localhost:8086/candidat` (ou `/candidats` selon la route) avec `Authorization: Bearer <token>`.

Lancer Keycloak (exemple Docker) :
```powershell
docker run -p 8080:8080 -e KEYCLOAK_ADMIN=admin -e KEYCLOAK_ADMIN_PASSWORD=admin quay.io/keycloak/keycloak:25.0.0 start-dev
```

## Demarrage

Ordre recommande : **Keycloak** -> **RabbitMQ** (atelier 4) -> **MySQL** (XAMPP/WAMP) -> **Eureka Server** ->
**Candidat** (declare `jobQueue`) -> **Candidature / Job** -> **Meeting / Notification** -> **API Gateway**.

```powershell
# 0. RabbitMQ (atelier 4) : service Windows ou console
rabbitmq-service start
# Interface de gestion : http://localhost:15672 (guest / guest)

# 1. Serveur Eureka
cd backend\backend\eureka
.\mvnw spring-boot:run

# 2. Microservices Spring Boot (terminaux séparés)
cd backend\backend\microservices\candidat
.\mvnw spring-boot:run        # si le wrapper est présent, sinon: mvn spring-boot:run

cd backend\backend\microservices\candidature
.\mvnw spring-boot:run

cd backend\backend\microservices\job
mvn spring-boot:run

# 3. Meeting (Node.js)
cd backend\backend\microservices\meeting
npm install
npm start

# 4. Notification (Python)
cd backend\backend\microservices\notification
python -m venv venv
.\venv\Scripts\Activate.ps1
python -m pip install -r requirements.txt
python -m uvicorn app.main:app --port 8084

# 5. API Gateway (point d'entrée unique)
cd backend\backend\gateway
mvn spring-boot:run
```

Vérification : http://localhost:8761 doit afficher `CANDIDAT`, `JOB`, `CANDIDATURE`, `MEETING`,
`NOTIFICATION` et `GATEWAY`.

La Gateway écoute sur **http://localhost:8086**. En l'absence d'Eureka, le profil statique
`mvn spring-boot:run -Dspring-boot.run.profiles=static` contacte directement les ports locaux.

## Endpoints utiles

| Service | URL |
|---|---|
| API Gateway | http://localhost:8086 · Swagger : http://localhost:8086/swagger-ui.html |
| Eureka (API registre) | http://localhost:8761/eureka/apps |
| Candidat | http://localhost:8081/actuator/health · http://localhost:8081/actuator/info |
| Job | http://localhost:8082/actuator/health · http://localhost:8082/actuator/metrics |
| Candidature | http://localhost:8085/actuator/health |
| Meeting | http://localhost:8083/api/meetings/hello · http://localhost:8083/health · http://localhost:8083/info |
| Notification | http://localhost:8084/api/notifications/hello · http://localhost:8084/health · http://localhost:8084/info |

Le statut de santé des services Spring est transmis à Eureka (`eureka.client.healthcheck.enabled=true`) :
arrêter MySQL fait passer `JOB` en `DOWN` dans le dashboard. Le indicateur personnalisé
`JobCustomHealthIndicator` permet aussi de simuler une panne avec `job.maintenance=true`.

## API Gateway (Partie 3)

Le projet `backend\backend\gateway` est le **point d'entrée unique** sur le port **8086**.
La documentation détaillée se trouve dans [`backend/backend/gateway/README.md`](backend/backend/gateway/README.md).

### Routes principales

| Entrée Gateway | Microservice cible |
|---|---|
| `http://localhost:8086/candidat` | Candidat (`/api/candidates`) |
| `http://localhost:8086/candidat/jobs` | Candidat → Job via OpenFeign (`/api/candidates/jobs`) |
| `http://localhost:8086/candidat/1/favorite-jobs/2` | Candidat → Job via OpenFeign (favoris) |
| `http://localhost:8086/jobs` | Job (`/api/jobs`) |
| `http://localhost:8086/candidature/hello` | Candidature (`/mic3/candidature/hello`) |
| `http://localhost:8086/meeting/hello` | Meeting (`/api/meetings/hello`) |
| `http://localhost:8086/notification/hello` | Notification (`/api/notifications/hello`) |

### Configuration statique et dynamique

- **Dynamique (profil par défaut)** : Eureka + `lb://candidat`, `lb://job`, etc.
- **Statique (`-Dspring-boot.run.profiles=static`)** : Eureka désactivé, URLs directes
  `http://localhost:8081` à `http://localhost:8085`.

### Question 2.b — algorithme par défaut

Spring Cloud LoadBalancer utilise **Round Robin** par défaut (`RoundRobinLoadBalancer`) :
les appels vers un service à plusieurs instances alternent dans l'ordre. Les logs
`spring.cloud.loadbalancer` et `reactor.netty.http.client` sont activés dans la Gateway
pour observer les instances réellement contactées.

### Question 3 — Random pour Candidat uniquement

`GatewayApplication` déclare :

```java
@LoadBalancerClients({
        @LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
})
```

`CandidatLoadBalancerConfig` fournit un `RandomLoadBalancer`. Il est placé hors du package
scanné pour ne pas contaminer le contexte global ; les autres services ne sont pas déclarés
et conservent donc le Round Robin par défaut. Un test vérifie cette portée (`Random` pour
Candidat, `RoundRobin` pour Job).

### Swagger agrégé

Le portail unique est **http://localhost:8086/swagger-ui.html**. Il regroupe les documents
OpenAPI de Candidat, Job, Meeting et Notification via les routes `/candidat/v3/api-docs`,
`/jobs/v3/api-docs`, `/meeting/v3/api-docs` et `/notification/v3/api-docs`.

### Collection Postman

[`documentation/postman/Atelier_API_Gateway.postman_collection.json`](documentation/postman/Atelier_API_Gateway.postman_collection.json)
contient au moins une requête par microservice, toutes dirigées vers `http://localhost:8086`.

### Bonus — Circuit Breaker

La route Candidat utilise Resilience4j avec le fallback `forward:/fallback/candidat`.
Si Candidat est arrêté, la Gateway renvoie `{"message":"Service Candidat temporairement indisponible","degraded":true}`.

## Communication entre microservices (Partie 4)

### OpenFeign — communication synchrone Candidat → Job

Candidat est configuré avec `spring-cloud-starter-openfeign` et `@EnableFeignClients`.
Le client `JobClient` appelle directement Job sur `http://localhost:8082` (propriété
`job.service.url`, surchargeable pour passer par Eureka).

| Endpoint Candidat | Appel Job | Description |
|---|---|---|
| `GET /api/candidates/jobs` | `GET /api/jobs` | Liste des offres |
| `GET /api/candidates/jobs/{id}` | `GET /api/jobs/{id}` | Détail d'une offre |
| `GET /api/candidates/{id}/favorite-jobs` | `GET /api/jobs/{id}` pour chaque favori | Favoris du candidat |
| `POST /api/candidates/{id}/favorite-jobs/{jobId}` | `GET /api/jobs/{jobId}` | Vérifie l'offre puis l'ajoute aux favoris |

Les identifiants des favoris sont stockés dans Candidat (`@ElementCollection Set<Long>`),
les offres restent dans la base de Job. Une erreur 404 de Job renvoie 404 ; une
indisponibilité de Job renvoie `502 Bad Gateway` avec un corps `ProblemDetail`.

Exemples :

```text
GET  http://localhost:8081/api/candidates/jobs
GET  http://localhost:8081/api/candidates/jobs/1
POST http://localhost:8081/api/candidates/1/favorite-jobs/2
GET  http://localhost:8081/api/candidates/1/favorite-jobs
```

### RabbitMQ — communication asynchrone Job → Candidat

À la création d'un Job, `JobService.create()` sauvegarde en MySQL puis `JobProducer`
publie un message texte dans la queue durable `jobQueue` :

```text
Nouvelle offre disponible : <nom du Job>
```

`JobConsumer` (Candidat) écoute `jobQueue` et affiche la notification dans sa console.
La publication est asynchrone : Job n'attend pas de réponse et continue son traitement REST.
Candidat doit être démarré en premier pour déclarer la queue.

Configuration commune (`application.properties` des deux services) :

```properties
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=guest
spring.rabbitmq.password=guest
```

Test manuel :

1. Démarrer RabbitMQ, Eureka, Candidat puis Job.
2. Créer une catégorie puis un Job via le Swagger de Job (`POST /api/jobs`).
3. Console Job : `Notification envoyée à RabbitMQ : Nouvelle offre disponible : ...`.
4. Console Candidat : bloc `NOUVELLE NOTIFICATION` avec le même texte.
5. Interface RabbitMQ (`http://localhost:15672`) : une queue `jobQueue` et un consommateur.
6. Arrêter Candidat, créer un Job : le message reste `Ready` ; redémarrer Candidat et
   vérifier qu'il est consommé.

Exemple de corps pour créer un Job :

```json
{
  "name": "Développeur Java",
  "description": "Développement de microservices",
  "available": true,
  "date": "2026-11-16",
  "categoryId": 1
}
```

## Plusieurs instances du même service

```powershell
# Candidat (H2 en mémoire : chaque instance a ses propres données)
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8091

# Meeting
$env:PORT=8093; npm start

# Notification
$env:PORT=8094; python -m uvicorn app.main:app --port 8094
```

Chaque instance possède un `instanceId` unique et apparaît séparément dans Eureka.

## Tests

```powershell
# Meeting
cd backend\backend\microservices\meeting; npm test

# Notification
cd backend\backend\microservices\notification
python -m pip install -r requirements-dev.txt
pytest

# API Gateway
cd backend\backend\gateway
mvn test

# Candidat (OpenFeign simulé + RabbitMQ désactivé dans les tests)
cd backend\backend\microservices\candidat
mvn test

# Job (publication RabbitMQ vérifiée sans broker)
cd backend\backend\microservices\job
mvn test
```

## Rendu attendu (à compléter par l'équipe)

- [ ] **Membres de l'équipe** : _noms / prénoms à renseigner ici_.
- [ ] **Capture d'écran du dashboard Eureka** : à ajouter dans `documentation/screenshots/eureka-dashboard.png`
      puis à insérer ici : `![Dashboard Eureka](documentation/screenshots/eureka-dashboard.png)`.
- [ ] **Capture d'écran du portail Swagger agrégé** : `documentation/screenshots/gateway-swagger.png`.
- [ ] **Capture d'écran des logs de load balancing Candidat** (question 3) :
      `documentation/screenshots/gateway-logs-loadbalancing.png`.
- [ ] **Capture d'écran du fallback CircuitBreaker** : `documentation/screenshots/gateway-circuitbreaker.png`.
- [ ] **Capture d'écran OpenFeign** (Swagger Candidat : `/api/candidates/jobs` et favoris) :
      `documentation/screenshots/openfeign-jobs.png`.
- [ ] **Captures RabbitMQ** (console Job, console Candidat, queue `jobQueue`) :
      `documentation/screenshots/rabbitmq-job-console.png`,
      `documentation/screenshots/rabbitmq-candidat-console.png`,
      `documentation/screenshots/rabbitmq-queue.png`.
- [ ] **Collection Postman** : `documentation/postman/Atelier_API_Gateway.postman_collection.json`.
- [ ] Projet poussé sur GitHub.
