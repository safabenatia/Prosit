const { createRemoteJWKSet, jwtVerify } = require('jose');

const JWKS_URI = process.env.KEYCLOAK_JWKS_URI
  || 'http://localhost:8080/realms/Job_Board_Realm/protocol/openid-connect/certs';
const ISSUER = process.env.KEYCLOAK_ISSUER
  || 'http://localhost:8080/realms/Job_Board_Realm';

const jwks = createRemoteJWKSet(new URL(JWKS_URI));

// Routes publiques (health/info/actuator/swagger)
const PUBLIC_PATHS = [
  '/health',
  '/info',
  '/actuator',
  '/swagger-ui',
  '/v3/api-docs'
];

function isPublic(req) {
  const url = req.originalUrl || req.url || '';
  return PUBLIC_PATHS.some((p) => url === p || url.startsWith(p + '/') || url.startsWith(p + '?'));
}

async function keycloakAuth(req, res, next) {
  if (isPublic(req)) return next();

  const auth = req.headers.authorization || '';
  if (!auth.startsWith('Bearer ')) {
    return res.status(401).json({ status: 401, error: 'Unauthorized', message: 'Missing Bearer token' });
  }

  const token = auth.substring('Bearer '.length).trim();
  try {
    const { payload } = await jwtVerify(token, jwks, { issuer: ISSUER });
    req.user = payload;
    return next();
  } catch (err) {
    return res.status(401).json({ status: 401, error: 'Unauthorized', message: 'Invalid or expired token' });
  }
}

module.exports = { keycloakAuth };
