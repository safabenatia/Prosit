// Run with: npm test
const { test, before, after } = require('node:test');
const assert = require('node:assert/strict');
const app = require('../src/app');
const { createEurekaClient, PORT, HOST } = require('../src/config/eureka');

let server;
let baseUrl;

before(async () => {
  server = app.listen(0);
  await new Promise((resolve) => server.once('listening', resolve));
  baseUrl = `http://localhost:${server.address().port}`;
});

after(() => server.close());

test('GET /health returns UP for Eureka', async () => {
  const res = await fetch(`${baseUrl}/health`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { status: 'UP' });
});

test('GET /info returns the name and version from package.json', async () => {
  const res = await fetch(`${baseUrl}/info`);
  assert.equal(res.status, 200);
  assert.deepEqual(await res.json(), { name: 'meeting', version: '1.0.0' });
});

test('Eureka instance is configured with MEETING and its health/info URLs', () => {
  const client = createEurekaClient();
  const { instance, eureka } = client.config;

  assert.equal(instance.app, 'MEETING');
  assert.equal(instance.port.$, PORT);
  assert.equal(instance.statusPageUrl, `http://${HOST}:${PORT}/info`);
  assert.equal(instance.healthCheckUrl, `http://${HOST}:${PORT}/health`);
  assert.equal(eureka.servicePath, '/eureka/apps/');
  assert.match(instance.instanceId, new RegExp(`:${PORT}$`));
});
