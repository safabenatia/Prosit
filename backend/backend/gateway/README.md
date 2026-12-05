# API Gateway — Atelier « Implementation_API_Gateway »

Gateway Spring Cloud qui fournit **un point d'entrée unique** vers les microservices du projet.

| Élément | Valeur |
|---|---|
| Port | **8086** (8085 est déjà utilisé par Candidature) |
| Technologie | Spring Boot 3.2.12 + Spring Cloud Gateway + Eureka Client |
| Découverte | Eureka Server sur `http://localhost:8761/eureka` |
| Portail Swagger | http://localhost:8086/swagger-ui.html |
| Collection Postman | [`documentation/postman/Atelier_API_Gateway.postman_collection.json`](../../../documentation/postman/Atelier_API_Gateway.postman_collection.json) |

## 1. Démarrage

### Mode dynamique (par défaut, avec Eureka)

Démarrer Eureka et les microservices, puis :

```powershell
cd backend\backend\gateway
mvn spring-boot:run
```

La Gateway s'enregistre dans Eureka et résout les services avec `lb://` :

| Service Eureka | URI utilisée par la Gateway |
|---|---|
| `CANDIDAT` | `lb://candidat` |
| `JOB` | `lb://job` |
| `CANDIDATURE` | `lb://candidature` |
| `MEETING` | `lb://meeting` |
| `NOTIFICATION` | `lb://notification` |

### Mode statique (sans Eureka)

Utile pour tester la Gateway seule, ou si Eureka n'est pas démarré :

```powershell
cd backend\backend\gateway
mvn spring-boot:run -Dspring-boot.run.profiles=static
```

Le profil `static` désactive Eureka (`eureka.client.enabled=false`) et utilise les ports réels du projet :

| Service | Port local |
|---|---:|
| Candidat | 8081 |
| Job | 8082 |
| Meeting | 8083 |
| Notification | 8084 |
| Candidature | 8085 |

## 2. Routes exposées

Les routes `*-DOCS` sont déclarées **avant** les routes génériques afin que
`/candidat/v3/api-docs` soit réécrit vers `/v3/api-docs` et non vers `/api/candidates/v3/api-docs`.

| Entrée Gateway | Cible après réécriture | Route |
|---|---|---|
| `GET /candidat` | `/api/candidates` | `CANDIDAT` |
| `GET /candidat/{id}` | `/api/candidates/{id}` | `CANDIDAT` |
| `GET /candidat/jobs` | `/api/candidates/jobs` (Candidat → Job via OpenFeign) | `CANDIDAT` |
| `POST /candidat/{id}/favorite-jobs/{jobId}` | `/api/candidates/{id}/favorite-jobs/{jobId}` | `CANDIDAT` |
| `GET /candidat/v3/api-docs` | `/v3/api-docs` | `CANDIDAT-DOCS` |
| `GET /jobs` | `/api/jobs` | `JOB` |
| `GET /jobs/{id}` | `/api/jobs/{id}` | `JOB` |
| `GET /jobs/v3/api-docs` | `/v3/api-docs` | `JOB-DOCS` |
| `GET /candidature/hello` | `/mic3/candidature/hello` | `CANDIDATURE` |
| `GET /meeting/hello` | `/api/meetings/hello` | `MEETING` |
| `GET /meeting/health` / `info` | `/health` / `/info` | `MEETING-HEALTH` |
| `GET /meeting/v3/api-docs` | `/v3/api-docs` | `MEETING-DOCS` |
| `GET /notification/hello` | `/api/notifications/hello` | `NOTIFICATION` |
| `GET /notification/health` / `info` | `/health` / `/info` | `NOTIFICATION-HEALTH` |
| `GET /notification/v3/api-docs` | `/v3/api-docs` | `NOTIFICATION-DOCS` |
| `GET /fallback/candidat` | réponse locale de repli | `GatewayFallbackController` |

Exemples :

```powershell
curl http://localhost:8086/candidat
curl http://localhost:8086/jobs
curl http://localhost:8086/candidature/hello
curl http://localhost:8086/meeting/hello
curl http://localhost:8086/notification/hello
```

## 3. Question 2.b — algorithme de load balancing par défaut

**Réponse : Round Robin.**

Spring Cloud LoadBalancer utilise par défaut `RoundRobinLoadBalancer`. Pour chaque appel
résolu par `lb://nom-du-service`, les instances disponibles sont parcourues dans l'ordre :
avec deux instances de Candidat sur `8081` et `8091`, les appels passent alternativement
par `8081`, `8091`, `8081`, etc.

Les logs sont activés dans `application.properties` :

```properties
logging.level.org.springframework.cloud.gateway=DEBUG
logging.level.org.springframework.cloud.loadbalancer=DEBUG
logging.level.reactor.netty.http.client=DEBUG
```

Ils permettent de voir la route sélectionnée et le port réellement contacté. C'est cette
répartition alternée qui sert de référence avant l'application de la stratégie Random.

## 4. Question 3 — Random uniquement pour Candidat

La stratégie est limitée au service `candidat` dans `GatewayApplication` :

```java
@LoadBalancerClients({
        @LoadBalancerClient(name = "candidat", configuration = CandidatLoadBalancerConfig.class)
})
```

`CandidatLoadBalancerConfig` (package `com.awd.loadbalancer`) remplace le bean de load
balancing par un `RandomLoadBalancer`. Les autres services (`job`, `candidature`, `meeting`,
`notification`) ne sont pas déclarés dans `@LoadBalancerClients` : ils conservent donc le
**Round Robin** par défaut.

La classe est volontairement placée **hors du package scanné** `com.awd.gateway` : sinon son
bean `ReactorLoadBalancer` serait enregistré dans le contexte principal et le
`@ConditionalOnMissingBean` du Round Robin par défaut ne s'appliquerait plus aux autres
services (Random deviendrait global). Le test `randomLoadBalancerIsScopedToCandidatOnly`
vérifie que Candidat utilise `RandomLoadBalancer` et Job `RoundRobinLoadBalancer`.

Pour observer la répartition avec deux instances Candidat :

```powershell
# Instance 1 (port 8081)
cd backend\backend\microservices\candidat
mvn spring-boot:run

# Instance 2 (port 8091)
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8091

# Plusieurs appels via la Gateway
1..10 | ForEach-Object { curl http://localhost:8086/candidat }
```

Avec Random, la suite des ports contactés n'est plus une alternance stricte. Les lignes
`reactor.netty.http.client` du log de la Gateway montrent l'instance choisie pour chaque
appel. C'est la capture à produire pour la question 3.

## 5. Swagger agrégé

Le portail unique est disponible sur :

**http://localhost:8086/swagger-ui.html**

`application.properties` déclare les documents OpenAPI suivants :

| Nom dans le portail | URL via la Gateway |
|---|---|
| Candidat | `/candidat/v3/api-docs` |
| Job | `/jobs/v3/api-docs` |
| Meeting | `/meeting/v3/api-docs` |
| Notification | `/notification/v3/api-docs` |

Le microservice Candidature n'expose pas de document OpenAPI dans ce projet (il ne possède
pas la dépendance springdoc), mais ses appels passent bien par la Gateway. Le portail agrège
donc les quatre services qui publient une documentation Swagger.

Vérification de la configuration :

```powershell
curl http://localhost:8086/v3/api-docs/swagger-config
```

## 6. Bonus — Circuit Breaker et fallback

La route `CANDIDAT` est protégée par Resilience4j :

```java
.circuitBreaker(c -> c.setName("candidatCB")
        .setFallbackUri("forward:/fallback/candidat"))
```

Si Candidat est indisponible, la Gateway renvoie une réponse dégradée HTTP 200 :

```json
{
  "message": "Service Candidat temporairement indisponible",
  "degraded": true
}
```

Test manuel : arrêter Candidat, puis appeler `http://localhost:8086/candidat/1`.

## 7. Collection Postman

Importer :

```text
documentation/postman/Atelier_API_Gateway.postman_collection.json
```

La variable `baseUrl` vaut `http://localhost:8086`. La collection contient au moins une
requête par microservice, les documents Swagger, les endpoints de santé Meeting/Notification
et le fallback du CircuitBreaker.

## 8. Tests

```powershell
cd backend\backend\gateway
mvn test
```

Vérifications réalisées pendant l'implémentation :

- démarrage de la Gateway en profil `static` ;
- routage réel vers des serveurs factices sur les ports 8081 à 8085 ;
- réécriture correcte des chemins, y compris les URLs de base (`/candidat`, `/jobs`, etc.) ;
- portail `/swagger-ui.html` en HTTP 200 et configuration Swagger avec les quatre services ;
- fallback du CircuitBreaker effectif après arrêt de Candidat ;
- `mvn test` et `mvn package` OK.

## 9. Captures à ajouter au rendu

- [ ] `documentation/screenshots/gateway-swagger.png` — portail Swagger agrégé.
- [ ] `documentation/screenshots/gateway-logs-loadbalancing.png` — logs montrant les instances
      Candidat contactées (question 3).
- [ ] `documentation/screenshots/gateway-circuitbreaker.png` — réponse de fallback.
- [ ] `documentation/screenshots/openfeign-jobs.png` — appels OpenFeign via la Gateway
      (`/candidat/jobs`, favoris).
