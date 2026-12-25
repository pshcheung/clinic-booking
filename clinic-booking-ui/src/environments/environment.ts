// Defaults also allow unit tests to import the application without a server.
// The browser replaces these values from runtime-config.json before bootstrap.
export const environment = {
  production: false,
  apiURL: 'http://localhost:8088',
  keycloakURL: 'http://localhost:8080',
  realm: 'clinic-booking',
  clientId: 'clinic-one-client'
};
