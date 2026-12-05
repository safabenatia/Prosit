"""Shared configuration of the notification microservice."""
import os

SERVICE_NAME = "notification"
SERVICE_VERSION = "1.0.0"

HOST = os.getenv("HOST", "localhost")
PORT = int(os.getenv("PORT", "8084"))
EUREKA_SERVER = os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka")
