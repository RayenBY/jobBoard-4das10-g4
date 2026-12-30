import { redirect } from "next/navigation";
import { GATEWAY_URL } from "@/lib/config";
import { getUser } from "@/lib/session";

/** Gives the Apple Wallet file of a card to the browser, which has no token of its own. */
export async function GET(_: Request, { params }: { params: Promise<{ serial: string }> }) {
  const { token } = await getUser();
  const { serial } = await params;
  const answer = await fetch(`${GATEWAY_URL}/api/cards/wallet/${encodeURIComponent(serial)}`, { headers: { Authorization: `Bearer ${token}` }, cache: "no-store" }).catch(() => null);
  if (!answer?.ok) redirect("/card?wallet=unavailable");
  return new Response(answer.body, { headers: { "Content-Type": "application/vnd.apple.pkpass", "Content-Disposition": 'attachment; filename="carte.pkpass"' } });
}
