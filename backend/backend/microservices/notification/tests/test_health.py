"""Run with: pytest"""
import asyncio

from fastapi.testclient import TestClient

from app import eureka as eureka_module
from app.config import EUREKA_SERVER, HOST, PORT, SERVICE_NAME, SERVICE_VERSION
from app.main import app

client = TestClient(app)


def test_health_returns_up():
    res = client.get("/health")
    assert res.status_code == 200
    assert res.json() == {"status": "UP"}


def test_info_returns_name_and_version():
    res = client.get("/info")
    assert res.status_code == 200
    assert res.json() == {"name": SERVICE_NAME, "version": SERVICE_VERSION}


def test_lifespan_registers_instance_with_health_and_info_urls(monkeypatch):
    calls = {}

    async def fake_init(**kwargs):
        calls["init"] = kwargs

    async def fake_stop():
        calls["stopped"] = True

    monkeypatch.setattr(eureka_module.eureka_client, "init_async", fake_init)
    monkeypatch.setattr(eureka_module.eureka_client, "stop_async", fake_stop)

    async def run_lifespan():
        async with eureka_module.lifespan(app):
            pass

    asyncio.run(run_lifespan())

    registration = calls["init"]
    assert registration["eureka_server"] == EUREKA_SERVER
    assert registration["app_name"] == SERVICE_NAME.upper()
    assert registration["instance_port"] == PORT
    assert registration["health_check_url"] == f"http://{HOST}:{PORT}/health"
    assert registration["status_page_url"] == f"http://{HOST}:{PORT}/info"
    assert registration["instance_id"] == eureka_module.instance_id()
    assert calls["stopped"] is True
