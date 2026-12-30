// The browser only talks to this site. This site talks to the Gateway and to Keycloak.
export const GATEWAY_URL = process.env.GATEWAY_URL ?? "http://localhost:8089";
export const KEYCLOAK_TOKEN_URL =
  (process.env.KEYCLOAK_URL ?? "http://localhost:8180") + "/realms/jobboard/protocol/openid-connect/token";
export const KEYCLOAK_CLIENT = "jobboard-client";
