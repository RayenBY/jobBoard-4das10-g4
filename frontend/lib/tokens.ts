import { KEYCLOAK_CLIENT, KEYCLOAK_TOKEN_URL } from "./config";

export const ACCESS_COOKIE = "skilloom_access";
export const REFRESH_COOKIE = "skilloom_refresh";
// httpOnly: the JavaScript of the page can never read the tokens
export const COOKIE_OPTIONS = { httpOnly: true, sameSite: "lax", path: "/" } as const;

export type Tokens = { access_token: string; refresh_token: string };
export type Claims = {
  sub: string;
  exp: number;
  preferred_username?: string;
  realm_access?: { roles?: string[] };
};

/** Asks Keycloak for tokens. Returns null when Keycloak refuses (wrong password, expired session). */
export async function requestTokens(params: Record<string, string>): Promise<Tokens | null> {
  const answer = await fetch(KEYCLOAK_TOKEN_URL, {
    method: "POST",
    body: new URLSearchParams({ client_id: KEYCLOAK_CLIENT, ...params }),
    cache: "no-store",
    signal: AbortSignal.timeout(10_000),
  });
  if (answer.status >= 500) throw new Error(`Keycloak answered ${answer.status}`);
  return answer.ok ? answer.json() : null;
}

/** Reads the content of a token. The Gateway and the services check its signature. */
export function readClaims(token: string | undefined): Claims | null {
  try {
    return JSON.parse(Buffer.from(token!.split(".")[1], "base64url").toString("utf8"));
  } catch {
    return null;
  }
}

export function isFresh(token: string | undefined): boolean {
  const claims = readClaims(token);
  return claims !== null && claims.exp * 1000 > Date.now() + 20_000;
}
