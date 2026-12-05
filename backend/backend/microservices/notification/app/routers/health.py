"""Health and info endpoints declared in Eureka (Atelier 2 - Partie 5)."""
from fastapi import APIRouter

from app.config import SERVICE_NAME, SERVICE_VERSION

router = APIRouter(tags=["Monitoring"])


@router.get("/health", summary="Health check used by Eureka")
def health() -> dict[str, str]:
    return {"status": "UP"}


@router.get("/info", summary="Instance information shown in the Eureka dashboard")
def info() -> dict[str, str]:
    return {"name": SERVICE_NAME, "version": SERVICE_VERSION}
