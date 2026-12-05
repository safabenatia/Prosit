"""Notification microservice - entry point.

Run:  uvicorn app.main:app --reload --port 8084
  or: python -m app.main
"""
import uvicorn
from fastapi import FastAPI

from app.config import PORT, SERVICE_VERSION
from app.eureka import lifespan
from app.keycloak import KeycloakAuthMiddleware
from app.routers import health, notification

app = FastAPI(
    title="Notification Microservice API",
    version=SERVICE_VERSION,
    description=(
        "Notification microservice (Python / FastAPI, no database). "
        "Only the hello endpoint is implemented; the notification logic is to be developed by students. "
        "Secured with Keycloak (OAuth2 / JWT)."
    ),
    contact={"name": "Badia Abouhdid"},
    servers=[{"url": f"http://localhost:{PORT}", "description": "Local"}],
    # Same URLs as the other microservices of the project
    docs_url="/swagger-ui",       # Swagger UI
    openapi_url="/v3/api-docs",   # OpenAPI JSON
    redoc_url="/redoc",           # alternative documentation
    lifespan=lifespan,            # Eureka registration / de-registration
)

# Keycloak security (OAuth2 / JWT) - public: /health, /info, /actuator, /swagger-ui, /v3/api-docs
app.add_middleware(KeycloakAuthMiddleware)

app.include_router(health.router)
app.include_router(notification.router)

# TODO (students): if you add other routers, include them here.


if __name__ == "__main__":
    uvicorn.run("app.main:app", host="0.0.0.0", port=PORT, reload=True)
