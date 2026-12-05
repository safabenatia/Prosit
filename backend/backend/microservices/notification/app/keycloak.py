"""Keycloak JWT validation (OAuth2 Resource Server) for FastAPI.

Validates Bearer tokens issued by Keycloak using the realm JWKS endpoint.
Public endpoints (health/info/swagger) are left open.
"""
from __future__ import annotations

import os
import time
from typing import Any, Dict, Optional

import httpx
from fastapi import Request
from fastapi.responses import JSONResponse
from jose import jwt
from starlette.middleware.base import BaseHTTPMiddleware

KEYCLOAK_JWKS_URI = os.getenv(
    "KEYCLOAK_JWKS_URI",
    "http://localhost:8080/realms/Job_Board_Realm/protocol/openid-connect/certs",
)
KEYCLOAK_ISSUER = os.getenv(
    "KEYCLOAK_ISSUER",
    "http://localhost:8080/realms/Job_Board_Realm",
)
KEYCLOAK_ALGORITHMS = os.getenv("KEYCLOAK_ALGORITHMS", "RS256").split(",")

PUBLIC_PATHS = (
    "/health",
    "/info",
    "/actuator",
    "/swagger-ui",
    "/v3/api-docs",
    "/redoc",
    "/openapi.json",
)

_jwks_cache: Dict[str, Any] = {"keys": [], "fetched_at": 0.0}
_JWKS_TTL_SECONDS = 300


def _is_public(path: str) -> bool:
    return any(path == p or path.startswith(p + "/") or path.startswith(p + "?") for p in PUBLIC_PATHS)


def _get_jwks() -> Dict[str, Any]:
    now = time.time()
    if _jwks_cache["keys"] and (now - _jwks_cache["fetched_at"] < _JWKS_TTL_SECONDS):
        return _jwks_cache
    resp = httpx.get(KEYCLOAK_JWKS_URI, timeout=5.0)
    resp.raise_for_status()
    data = resp.json()
    _jwks_cache["keys"] = data.get("keys", [])
    _jwks_cache["fetched_at"] = now
    return _jwks_cache


def _get_signing_key(token: str) -> Optional[Dict[str, Any]]:
    header = jwt.get_unverified_header(token)
    kid = header.get("kid")
    jwks = _get_jwks()
    for key in jwks.get("keys", []):
        if key.get("kid") == kid:
            return key
    # Refresh once on kid miss (key rotation)
    _jwks_cache["fetched_at"] = 0.0
    jwks = _get_jwks()
    for key in jwks.get("keys", []):
        if key.get("kid") == kid:
            return key
    return None


class KeycloakAuthMiddleware(BaseHTTPMiddleware):
    async def dispatch(self, request: Request, call_next):
        if _is_public(request.url.path):
            return await call_next(request)

        auth = request.headers.get("Authorization", "")
        if not auth.startswith("Bearer "):
            return JSONResponse(status_code=401, content={"status": 401, "error": "Unauthorized", "message": "Missing Bearer token"})

        token = auth[len("Bearer "):].strip()
        try:
            key = _get_signing_key(token)
            if key is None:
                return JSONResponse(status_code=401, content={"status": 401, "error": "Unauthorized", "message": "No matching signing key"})
            payload = jwt.decode(
                token,
                key,
                algorithms=KEYCLOAK_ALGORITHMS,
                issuer=KEYCLOAK_ISSUER,
                options={"verify_aud": False},
            )
            request.state.user = payload
        except Exception as exc:
            return JSONResponse(status_code=401, content={"status": 401, "error": "Unauthorized", "message": f"Invalid token: {exc.__class__.__name__}"})

        return await call_next(request)
