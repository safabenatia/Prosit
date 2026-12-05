# candidat microservice

Spring Boot 3.2 / Java 17 service exposing a REST API for **Candidate** and **Address**
(one-to-one: `candidate.address_id -> address.id`, unique), with H2 and Swagger.

## Run
```bash
mvn spring-boot:run
```
- Swagger UI: http://localhost:8081/swagger-ui.html
- OpenAPI JSON: http://localhost:8081/v3/api-docs
- H2 console: http://localhost:8081/h2 (user `Badia`, empty password; the JDBC URL is printed in the startup log
  because `spring.datasource.url` is commented out. Uncomment it or set `jdbc:h2:mem:candidat` for a fixed URL.)

## Endpoints
| Method | Path | Description |
|---|---|---|
| GET | /api/candidates | List candidates |
| GET | /api/candidates/{id} | Get one candidate |
| POST | /api/candidates | Create candidate (address optional, created with it) |
| PUT | /api/candidates/{id} | Update candidate (and its address if given) |
| DELETE | /api/candidates/{id} | Delete candidate and its address |
| PUT | /api/candidates/{id}/address/{addressId} | Link an existing address |
| DELETE | /api/candidates/{id}/address | Unlink the address (address is kept) |
| GET | /api/addresses | List addresses |
| GET | /api/addresses/{id} | Get one address |
| POST | /api/addresses | Create address |
| PUT | /api/addresses/{id} | Update address |
| DELETE | /api/addresses/{id} | Delete address (unlinked from its candidate first) |
| GET | /api/candidates/jobs | List jobs through OpenFeign (`JobClient`) |
| GET | /api/candidates/jobs/{id} | Get one job through OpenFeign |
| GET | /api/candidates/{id}/favorite-jobs | Favorites resolved through OpenFeign |
| POST | /api/candidates/{id}/favorite-jobs/{jobId} | Add a favorite after checking it in Job |

Errors: 400 validation, 404 not found, 409 duplicate email / address already taken (RFC 7807 JSON).

## Communication with Job

### OpenFeign (synchronous)
`JobClient` calls Job on `${job.service.url:http://localhost:8082}`. Favorite job ids are
stored locally in `candidate_favorite_jobs` (`@ElementCollection Set<Long>`); Job remains
the only owner of job data. A Job 404 becomes a 404, any other Feign failure a 502.

### RabbitMQ (asynchronous)
`RabbitMQConfig` declares the durable `jobQueue`. `JobConsumer` listens to it and logs:

```text
================ NOUVELLE NOTIFICATION ================
Nouvelle offre disponible : <nom du Job>
========================================================
```

Start Candidat before Job so the queue exists. Tests set
`spring.rabbitmq.listener.simple.auto-startup=false`.

## Example
```json
POST /api/candidates
{
  "firstname": "Badia",
  "lastname": "Abouhdid",
  "email": "badia@example.com",
  "address": { "street": "Avenue Habib Bourguiba", "houseNumber": "12", "zipCode": "1001" }
}
```

## Structure
```
com.awd.candidat
├── client       JobClient (OpenFeign -> Job)
├── config       OpenApiConfig, RabbitMQConfig (jobQueue)
├── consumer     JobConsumer (RabbitMQ listener)
├── controller   CandidateController, AddressController
├── dto          request/response records with validation + @Schema, JobDTO
├── entity       Candidate, Address (JPA)
├── exception    GlobalExceptionHandler, ResourceNotFoundException, ConflictException
├── mapper       CandidatMapper (entity <-> DTO)
├── repository   Spring Data JPA repositories
└── service      CandidateService, AddressService
```

Tests: `mvn test` (integration tests with MockMvc).
