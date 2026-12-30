import "server-only";
import { redirect } from "next/navigation";
import { GATEWAY_URL } from "./config";
import { getUser } from "./session";

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(message);
  }
}

const MESSAGES: Record<number, string> = {
  400: "Certaines informations ne sont pas valides.",
  403: "Vous n'avez pas le droit de faire cette action.",
  404: "Cet élément n'existe pas ou n'existe plus.",
  409: "Cette action n'est pas possible dans l'état actuel.",
  503: "Ce service ne répond pas pour le moment. Réessayez dans quelques secondes.",
};

/** Calls a microservice through the Gateway, with the token of the user. */
export async function api<T>(path: string, method = "GET", body?: unknown): Promise<T> {
  const { token } = await getUser();
  let answer: Response;
  try {
    answer = await fetch(GATEWAY_URL + path, {
      method,
      headers: { Authorization: `Bearer ${token}`, ...(body !== undefined && { "Content-Type": "application/json" }) },
      body: body === undefined ? undefined : JSON.stringify(body),
      cache: "no-store",
      signal: AbortSignal.timeout(15_000),
    });
  } catch {
    throw new ApiError(503, MESSAGES[503]);
  }
  if (answer.status === 401) redirect("/login?expired=1");
  const text = await answer.text();
  if (!answer.ok) {
    const status = answer.status >= 500 ? 503 : answer.status;
    throw new ApiError(status, MESSAGES[status] ?? MESSAGES[400], readFields(text));
  }
  return (text ? JSON.parse(text) : undefined) as T;
}

/** The services name the invalid fields "errors" (MS2) or "fields" (MS7). */
function readFields(text: string): Record<string, string> {
  try {
    const json = JSON.parse(text);
    const fields = json.errors ?? json.fields;
    return fields && !Array.isArray(fields) && typeof fields === "object" ? fields : {};
  } catch {
    return {};
  }
}

export type Loaded<T> = { data: T | null; error: string | null };

/** Reads data for a page. A stopped service gives an error to show, not a broken page. Not found gives null. */
export async function load<T>(path: string): Promise<Loaded<T>> {
  try {
    return { data: await api<T>(path), error: null };
  } catch (error) {
    if (!(error instanceof ApiError)) throw error;
    return { data: null, error: error.status === 404 ? null : error.message };
  }
}
