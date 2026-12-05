"""Eureka registration of the Notification microservice (Atelier 1 - Partie 3)."""
import logging
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client

from app.config import EUREKA_SERVER, HOST, PORT, SERVICE_NAME

logger = logging.getLogger(__name__)


def instance_id() -> str:
    """Unique id per instance, so several ports give several Eureka instances."""
    return f"{HOST}:{SERVICE_NAME}:{PORT}"


@asynccontextmanager
async def lifespan(app):
    """Register at startup and de-register at shutdown (FastAPI lifespan)."""
    try:
        await eureka_client.init_async(
            eureka_server=EUREKA_SERVER,
            app_name=SERVICE_NAME.upper(),
            instance_id=instance_id(),
            instance_host=HOST,
            instance_ip="127.0.0.1",
            instance_port=PORT,
            home_page_url=f"http://{HOST}:{PORT}/swagger-ui",
            status_page_url=f"http://{HOST}:{PORT}/info",
            health_check_url=f"http://{HOST}:{PORT}/health",
            should_discover=False,
        )
        logger.info("NOTIFICATION (port %s) registered in Eureka", PORT)
    except Exception:
        # The service must remain usable when Eureka is not (yet) running.
        logger.exception("Could not register NOTIFICATION in Eureka")

    try:
        yield
    finally:
        try:
            await eureka_client.stop_async()
        except Exception:
            logger.exception("Could not de-register NOTIFICATION from Eureka")
