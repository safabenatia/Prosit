# meeting microservice

Node.js / Express microservice, **no database**, documented with Swagger (OpenAPI 3).
It exposes one endpoint for now; the meeting logic is a TODO for students (see [TODO.md](TODO.md)).

## Run
```bash
npm install
npm start          # or: npm run dev  (auto-restart on changes)
```
- API: http://localhost:8083/api/meetings/hello
- Health: http://localhost:8083/health
- Info (lien Eureka): http://localhost:8083/info
- Swagger UI: http://localhost:8083/swagger-ui
- OpenAPI JSON: http://localhost:8083/v3/api-docs

Port: `8083` by default (candidat = 8081, job = 8082). Change with `PORT=9000 npm start`.

## Endpoint
| Method | Path | Response |
|---|---|---|
| GET | /api/meetings/hello | `200 {"message": "hello I'm microservice meeting"}` |
| GET | /health | `200 {"status": "UP"}` |
| GET | /info | `200 {"name": "meeting", "version": "1.0.0"}` |

## Eureka
Le service s'enregistre automatiquement sous le nom `MEETING` auprès de
`http://localhost:8761/eureka` (dépendance `eureka-js-client`).
Les URL `healthCheckUrl` et `statusPageUrl` de l'instance sont `/health` et `/info`.

Variables d'environnement (optionnelles) :
`PORT`, `HOST`, `IP_ADDR`, `EUREKA_HOST`, `EUREKA_PORT`.

Pour lancer deux instances :
```bash
npm start                 # port 8083
PORT=8093 npm start       # port 8093 (PowerShell : $env:PORT=8093; npm start)
```
Les deux instances apparaissent dans le dashboard Eureka avec des ports différents.

## Tests
```bash
npm test
```
Uses Node's built-in test runner (`node:test`), Node 18+.

## Structure
```
meeting/
├── src/
│   ├── server.js                      starts the HTTP server
│   ├── app.js                         Express app: JSON, Swagger, routes, 404, errors
│   ├── config/swagger.js              OpenAPI spec (document new routes here)
│   ├── routes/meeting.routes.js       URL -> controller mapping
│   └── controllers/meeting.controller.js   request handling (hello + TODO)
├── test/hello.test.js
├── TODO.md                            work for students
└── package.json
```
