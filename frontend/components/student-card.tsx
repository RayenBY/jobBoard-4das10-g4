import { shortDate } from "@/lib/dates";
import { CARD_STATUS } from "@/lib/labels";
import type { StudentCard } from "@/lib/types";
import { Tag } from "./ui";
import { Mark, Weave } from "./weave";

/** The colour comes from the program (MS1). It is only a band: the text stays readable with any colour. */
export function StudentCardView({ card, color }: { card: StudentCard; color?: string | null }) {
  const band = color && /^#[0-9a-f]{6}$/i.test(color) ? color : "#2563eb";
  const status = CARD_STATUS[card.status];
  return (
    <article className="relative overflow-hidden rounded-card bg-ink text-white shadow-raised">
      <Weave className="h-16 w-full" columns={14} rows={2} colors={[band, "#93c5fd", band, "#f59e0b"]} />
      <div className="p-6">
        <div className="mb-6 flex items-center justify-between gap-3"><span className="flex items-center gap-2 font-bold"><Mark size={24} />Skilloom</span><Tag tone={status.tone}>{status.text}</Tag></div>
        <h2 className="text-2xl font-bold">{card.fullName}</h2>
        <p className="mb-6 text-slate-300">{[card.programName, card.className].filter(Boolean).join(" · ")}</p>
        <dl className="flex justify-between gap-4 text-[15px]">
          <div><dt className="text-[13px] text-slate-300">Numéro</dt><dd className="break-all font-semibold tabular-nums">{card.cardNumber}</dd></div>
          {card.expiresAt && <div className="text-right"><dt className="text-[13px] text-slate-300">Valable jusqu&apos;au</dt><dd className="font-semibold">{shortDate(card.expiresAt)}</dd></div>}
        </dl>
      </div>
    </article>
  );
}
