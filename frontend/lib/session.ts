import "server-only";
import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { cache } from "react";
import { ACCESS_COOKIE, readClaims } from "./tokens";
import type { Role } from "./types";

export type User = { username: string; role: Role; token: string };

/** The person who is logged in. The role only decides what is shown: each service checks it again. */
export const getUser = cache(async (): Promise<User> => {
  const token = (await cookies()).get(ACCESS_COOKIE)?.value;
  const claims = readClaims(token);
  if (!token || !claims) redirect("/login");
  const roles = claims.realm_access?.roles ?? [];
  const role = (["ADMIN", "TUTOR", "STUDENT"] as const).find((r) => roles.includes(r)) ?? "STUDENT";
  return { username: claims.preferred_username ?? "compte", role, token };
});

/** Sends the visitor home when the page is not for their role. */
export async function requireRole(...allowed: Role[]): Promise<User> {
  const user = await getUser();
  if (!allowed.includes(user.role)) redirect("/");
  return user;
}
