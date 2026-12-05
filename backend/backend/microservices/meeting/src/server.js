const app = require('./app');
const { createEurekaClient } = require('./config/eureka');

const PORT = Number(process.env.PORT || 8083);
const RETRY_DELAY_MS = 30000;

const server = app.listen(PORT, () => {
  console.log(`meeting microservice running on http://localhost:${PORT}`);
  console.log(`Swagger UI: http://localhost:${PORT}/swagger-ui`);
});

const eurekaClient = createEurekaClient();
let retryTimer;

function registerWithEureka() {
  eurekaClient.start((error) => {
    if (error) {
      // The microservice stays available even if Eureka starts later.
      console.warn(`Eureka registration failed, retrying in ${RETRY_DELAY_MS / 1000}s:`, error.message);
      retryTimer = setTimeout(registerWithEureka, RETRY_DELAY_MS);
      return;
    }
    console.log(`MEETING (port ${PORT}) registered in Eureka`);
  });
}

registerWithEureka();

function shutdown(signal) {
  console.log(`${signal} received, shutting down meeting...`);
  clearTimeout(retryTimer);
  eurekaClient.stop(() => server.close(() => process.exit(0)));
}

process.on('SIGINT', () => shutdown('SIGINT'));
process.on('SIGTERM', () => shutdown('SIGTERM'));
