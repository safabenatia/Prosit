/** Health and info endpoints used by Eureka (Atelier 2 - Partie 5). */
const { Router } = require('express');
const packageJson = require('../../package.json');

const router = Router();

// Eureka calls this URL to check that the instance is alive.
router.get('/health', (req, res) => {
  res.status(200).json({ status: 'UP' });
});

// The instance link in the Eureka dashboard points to this URL.
router.get('/info', (req, res) => {
  res.status(200).json({
    name: packageJson.name,
    version: packageJson.version,
  });
});

module.exports = router;
