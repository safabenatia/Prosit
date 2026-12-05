/**
 * Eureka client configuration of the Meeting microservice (Atelier 1 - Partie 3).
 *
 * The instance is registered as MEETING. The port is read from PORT so that
 * several instances can run side by side, each with its own health/info URLs.
 */
const { Eureka } = require('eureka-js-client');

const PORT = Number(process.env.PORT || 8083);
const HOST = process.env.HOST || 'localhost';
const IP_ADDR = process.env.IP_ADDR || '127.0.0.1';
const EUREKA_HOST = process.env.EUREKA_HOST || 'localhost';
const EUREKA_PORT = Number(process.env.EUREKA_PORT || 8761);

function createEurekaClient() {
  return new Eureka({
    instance: {
      app: 'MEETING',
      // Must be unique: two instances on two ports are two distinct instances.
      instanceId: `${HOST}:meeting:${PORT}`,
      hostName: HOST,
      ipAddr: IP_ADDR,
      port: { $: PORT, '@enabled': 'true' },
      vipAddress: 'meeting',
      homePageUrl: `http://${HOST}:${PORT}/swagger-ui`,
      statusPageUrl: `http://${HOST}:${PORT}/info`,
      healthCheckUrl: `http://${HOST}:${PORT}/health`,
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn',
      },
    },
    eureka: {
      host: EUREKA_HOST,
      port: EUREKA_PORT,
      // Spring Boot Eureka exposes /eureka/apps (not the legacy /eureka/v2/apps).
      servicePath: '/eureka/apps/',
      preferIpAddress: true,
      fetchRegistry: false,
      heartbeatInterval: 30000,
      maxRetries: 3,
    },
  });
}

module.exports = { createEurekaClient, PORT, HOST };
