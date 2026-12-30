"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { ACCESS_COOKIE, COOKIE_OPTIONS, REFRESH_COOKIE, requestTokens } from "@/lib/tokens";
import type { FormState } from "./run";

export async function login(_: FormState, data: FormData): Promise<FormState> {
  const username = String(data.get("username") ?? "").trim();
  const password = String(data.get("password") ?? "");
  let tokens;
  try {
    tokens = await requestTokens({ grant_type: "password", username, password });
  } catch {
    return { ok: false, message: "Keycloak ne répond pas. Vérifiez qu'il est démarré, puis réessayez." };
  }
  if (!tokens) return { ok: false, message: "Nom d'utilisateur ou mot de passe incorrect." };

  const jar = await cookies();
  jar.set(ACCESS_COOKIE, tokens.access_token, COOKIE_OPTIONS);
  jar.set(REFRESH_COOKIE, tokens.refresh_token, COOKIE_OPTIONS);
  redirect("/");
}

export async function logout() {
  const jar = await cookies();
  jar.delete(ACCESS_COOKIE);
  jar.delete(REFRESH_COOKIE);
  redirect("/login");
}
