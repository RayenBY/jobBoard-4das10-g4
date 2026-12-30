import "server-only";
import { revalidatePath } from "next/cache";
import { ApiError } from "@/lib/api";

export type FormState = { ok: boolean; message?: string; fields?: Record<string, string> } | null;

/**
 * Runs the calls of a form, then shows the new data on the page.
 * "reasons" explains a refusal (409, 404...) with the words of this form.
 */
export async function run(work: () => Promise<unknown>, success: string, reasons: Record<number, string> = {}): Promise<FormState> {
  try {
    await work();
  } catch (error) {
    if (!(error instanceof ApiError)) throw error; // redirections pass through here too
    return { ok: false, message: reasons[error.status] ?? error.message, fields: error.fields };
  }
  revalidatePath("/", "layout");
  return { ok: true, message: success };
}

export const text = (data: FormData, name: string) => String(data.get(name) ?? "").trim() || null;
export const number = (data: FormData, name: string) => {
  const value = text(data, name);
  return value === null ? null : Number(value);
};
/** An identifier for a URL: always a whole number, so that a form cannot change the path. */
export function id(data: FormData, name = "id"): number {
  const value = Number(data.get(name));
  if (!Number.isSafeInteger(value) || value <= 0) throw new ApiError(400, "Choisissez un élément dans la liste.");
  return value;
}
