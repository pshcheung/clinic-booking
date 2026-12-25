import { environment } from './environments/environment';

async function start() {
  const response = await fetch('/runtime-config.json', { cache: 'no-store' });
  if (!response.ok) {
    throw new Error('Unable to load runtime configuration');
  }
  const config = await response.json();
  for (const key of ['apiURL', 'keycloakURL'] as const) {
    if (typeof config[key] !== 'string' || !/^https?:\/\/[^/]+\/?$/.test(config[key])) {
      throw new Error(`Invalid runtime configuration: ${key}`);
    }
  }
  if (typeof config.realm !== 'string' || !config.realm ||
      typeof config.clientId !== 'string' || !config.clientId) {
    throw new Error('Invalid Keycloak realm or client ID');
  }
  Object.assign(environment, {
    apiURL: config.apiURL.replace(/\/+$/, ''),
    keycloakURL: config.keycloakURL.replace(/\/+$/, ''),
    realm: config.realm,
    clientId: config.clientId
  });
  // Load application modules after configuration has been applied.
  const { bootstrap } = await import('./bootstrap');
  await bootstrap();
}

start().catch(error => console.error(error));
