import { NextResponse, type NextRequest } from "next/server";
import { ACCESS_COOKIE, COOKIE_OPTIONS, isFresh, REFRESH_COOKIE, requestTokens } from "./lib/tokens";

/** Before every page: no session goes to the login page, and an expired access token is renewed. */
export async function proxy(request: NextRequest) {
  if (isFresh(request.cookies.get(ACCESS_COOKIE)?.value)) return NextResponse.next();

  const refreshToken = request.cookies.get(REFRESH_COOKIE)?.value;
  const tokens = refreshToken
    ? await requestTokens({ grant_type: "refresh_token", refresh_token: refreshToken }).catch(() => null)
    : null;

  if (!tokens) {
    const login = new URL("/login", request.url);
    if (refreshToken) login.searchParams.set("expired", "1");
    const response = NextResponse.redirect(login, 303);
    response.cookies.delete(ACCESS_COOKIE);
    response.cookies.delete(REFRESH_COOKIE);
    return response;
  }

  request.cookies.set(ACCESS_COOKIE, tokens.access_token); // for the page being opened
  const response = NextResponse.next({ request });
  response.cookies.set(ACCESS_COOKIE, tokens.access_token, COOKIE_OPTIONS); // for the next ones
  response.cookies.set(REFRESH_COOKIE, tokens.refresh_token, COOKIE_OPTIONS);
  return response;
}

export const config = { matcher: ["/((?!login|_next/static|_next/image|icon.svg|favicon.ico).*)"] };
