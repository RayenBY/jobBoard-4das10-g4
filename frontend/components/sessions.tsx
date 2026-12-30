import { Check, X } from "lucide-react";
import { answerInvitation } from "@/lib/actions/sessions";
import { longDate, time } from "@/lib/dates";
import { SESSION_STATUS, SESSION_TYPES } from "@/lib/labels";
import type { Participant, Session } from "@/lib/types";
import { ActionForm, Submit } from "./form";
import { RowLink, Tag } from "./ui";

export const when = (session: Session) =>
  session.startAt ? `${longDate(session.startAt)}, ${time(session.startAt)} – ${time(session.endAt!)}` : "Date à définir";

export function SessionRow({ session, toClose = false }: { session: Session; toClose?: boolean }) {
  const status = toClose ? { text: "À clôturer", tone: "warning" as const } : SESSION_STATUS[session.status];
  return (
    <RowLink href={`/sessions/${session.id}`}>
      <span className="min-w-0">
        <span className="block font-semibold">{session.title}</span>
        <span className="block text-[14px] text-soft first-letter:uppercase">{when(session)}{session.room && ` · ${session.room.name}`}</span>
      </span>
      <span className="flex items-center gap-3">
        <span className="text-[14px] text-soft">{SESSION_TYPES[session.type]}</span>
        <Tag tone={status.tone}>{status.text}</Tag>
      </span>
    </RowLink>
  );
}

/** Two answers for one invitation. The current answer is the filled button. */
export function InvitationButtons({ participant, title }: { participant: Participant; title: string }) {
  return (
    <ActionForm action={answerInvitation} className="flex flex-wrap gap-2">
      <input type="hidden" name="id" value={participant.id} />
      <Submit name="response" value="ACCEPTED" look={participant.response === "ACCEPTED" ? "primary" : "secondary"} label={`Je viens : ${title}`}><Check className="size-4" aria-hidden="true" />Je viens</Submit>
      <Submit name="response" value="DECLINED" look={participant.response === "DECLINED" ? "primary" : "secondary"} label={`Absent : ${title}`}><X className="size-4" aria-hidden="true" />Absent</Submit>
    </ActionForm>
  );
}
