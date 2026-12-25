#!/bin/sh
set -eu
: "${API_URL:?Set API_URL}"
: "${KEYCLOAK_URL:?Set KEYCLOAK_URL}"
jq -n \
  --arg apiURL "$API_URL" \
  --arg keycloakURL "$KEYCLOAK_URL" \
  --arg realm "${KEYCLOAK_REALM:-clinic-booking}" \
  --arg clientId "${KEYCLOAK_CLIENT_ID:-clinic-one-client}" \
  '{apiURL: $apiURL, keycloakURL: $keycloakURL, realm: $realm, clientId: $clientId}' \
  > /usr/share/nginx/html/runtime-config.json
