import type { Metadata } from "next";
import { CalendarCheck2, CalendarDays, CircleCheckBig, MapPin, Video } from "lucide-react";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ActionForm, Confirm, Field, Submit } from "@/components/form";
import { ScheduleFields } from "@/components/schedule-fields";
import { InvitationButtons, when } from "@/components/sessions";
import { Card, PageHeader, Person, ServiceError, Tag } from "@/components/ui";
import { closeSession, planSession, recordAttendance } from "@/lib/actions/sessions";
import { load } from "@/lib/api";
import { myProfile, namesOf } from "@/lib/data";
import { DAYS, RESPONSES, SESSION_STATUS, SESSION_TYPES } from "@/lib/labels";
import { getUser } from "@/lib/session";
import { commonSlots } from "@/lib/slots";
import type { Availability, Course, Participant, Room, Session } from "@/lib/types";

export const metadata: Metadata = { title: "Séance" };

export default async function SessionPage({ params }: { params: Promise<{ id: string }> }) {
  const id = Number((await params).id);
  if (!Number.isSafeInteger(id)) notFound();
  const { role } = await getUser();
  const [found, people] = await Promise.all([load<Session>(`/api/scheduling/sessions/${id}`), load<Participant[]>(`/api/scheduling/sessions/${id}/participants`)]);
  if (found.error) return <ServiceError of={found} name="Séances" />;
  const session = found.data;
  if (!session) notFound();
  const participants = people.data ?? [];
  const [course, nameOf, me] = await Promise.all([load<Course>(`/api/courses/${session.courseId}`), namesOf(participants.map((p) => p.userId)), role === "STUDENT" ? myProfile() : null]);
  const mine = participants.find((p) => p.userId === me?.data?.id);
  const staff = role !== "STUDENT";
  const open = session.status === "TO_SCHEDULE" || session.status === "PLANNED";
  const status = SESSION_STATUS[session.status];

  return (
    <>
      <PageHeader title={session.title} intro={<Link href={`/courses/${session.courseId}`} className="underline underline-offset-4 hover:text-primary-dark">{course.data?.title ?? "Voir le cours"}</Link>}>
        {staff && session.status === "PLANNED" && <CloseButton id={session.id} />}
        {staff && open && <CancelButton id={session.id} />}
      </PageHeader>
      <div className="grid items-start gap-5 xl:grid-cols-[1.2fr_1fr]">
        <div className="flex flex-col gap-5">
          <Card>
            <div className="mb-4 flex flex-wrap gap-2"><Tag tone={status.tone}>{status.text}</Tag><Tag>{SESSION_TYPES[session.type]}</Tag></div>
            <ul className="flex flex-col gap-3">
              <li className="flex items-center gap-3"><CalendarDays className="size-5 shrink-0 text-primary" aria-hidden="true" /><span className="font-semibold first-letter:uppercase">{when(session)}</span></li>
              {session.room && <li className="flex items-center gap-3"><MapPin className="size-5 shrink-0 text-primary" aria-hidden="true" />{session.room.name}{session.room.building && `, ${session.room.building}`}</li>}
              {session.meetingLink && /^https?:\/\//.test(session.meetingLink) && <li className="flex items-center gap-3"><Video className="size-5 shrink-0 text-primary" aria-hidden="true" /><a href={session.meetingLink} target="_blank" rel="noreferrer" className="break-all font-semibold text-primary-dark underline underline-offset-4">Rejoindre en ligne</a></li>}
            </ul>
            {session.description && <p className="mt-4 max-w-prose whitespace-pre-line border-t border-line pt-4">{session.description}</p>}
            {mine && session.status === "PLANNED" && <div className="mt-5 border-t border-line pt-5"><p className="mb-3 font-semibold">Serez-vous présent ?</p><InvitationButtons participant={mine} title={session.title} /></div>}
          </Card>
          {staff && open && <Plan session={session} userIds={participants.map((p) => p.userId)} />}
        </div>
        <Card title={`Participants (${participants.length})`}>
          <ServiceError of={people} name="Participants" />
          <ul className="divide-y divide-line">
            {participants.map((p) => (
              <li key={p.id} className="flex min-h-16 flex-wrap items-center justify-between gap-2 py-2">
                <Person id={p.userId} name={nameOf(p.userId)} detail={p.userId === mine?.userId ? "C'est vous" : undefined} />
                <span className="flex items-center gap-2">
                  {session.startAt && <Tag tone={RESPONSES[p.response].tone}>{RESPONSES[p.response].text}</Tag>}
                  {p.attended && <Tag tone="success"><CircleCheckBig className="size-3.5" aria-hidden="true" />A participé</Tag>}
                  {staff && session.status === "PLANNED" && !p.attended && (
                    <ActionForm action={recordAttendance}><input type="hidden" name="id" value={p.id} /><Submit look="ghost" name="attended" value="true" label={`Noter ${nameOf(p.userId)} présent`}>Présent</Submit></ActionForm>
                  )}
                </span>
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </>
  );
}

function CloseButton({ id }: { id: number }) {
  return (
    <Confirm action={closeAsDone} id={id} look="primary" button={<><CalendarCheck2 className="size-4" aria-hidden="true" />Terminer</>} title="Terminer cette séance ?"
      text="Un sondage anonyme s'ouvrira pour le groupe. Notez d'abord les présences : la séance ne sera plus modifiable." confirm="Terminer la séance" danger={false} />
  );
}

function CancelButton({ id }: { id: number }) {
  return <Confirm action={closeAsCancelled} id={id} button="Annuler la séance" title="Annuler cette séance ?" text="La séance ne sera plus modifiable. Vous pourrez en créer une autre pour ce groupe." confirm="Annuler la séance" />;
}

async function closeAsDone(...[state, data]: Parameters<typeof closeSession>) {
  "use server";
  data.set("status", "DONE");
  return closeSession(state, data);
}
async function closeAsCancelled(...[state, data]: Parameters<typeof closeSession>) {
  "use server";
  data.set("status", "CANCELLED");
  return closeSession(state, data);
}

async function Plan({ session, userIds }: { session: Session; userIds: number[] }) {
  const [rooms, ...free] = await Promise.all([
    load<Room[]>("/api/scheduling/rooms"),
    ...userIds.map((userId) => load<Availability[]>(`/api/scheduling/availabilities?userId=${userId}`)),
  ]);
  const slots = commonSlots(userIds, free.flatMap((answer) => answer.data ?? []));
  return (
    <Card title={session.startAt ? "Modifier la séance" : "Planifier la séance"}>
      <p className="mb-5 rounded-control bg-primary-soft px-4 py-3">
        {slots.length > 0 ? <><strong>Tout le groupe est libre :</strong> {slots.map((s) => `${DAYS[s.day].toLowerCase()} ${s.start} – ${s.end}`).join(", ")}.</> : "Aucun créneau commun : tous les étudiants n'ont pas indiqué leurs disponibilités, ou elles ne se croisent pas."}
      </p>
      <ActionForm action={planSession} className="flex flex-col gap-4" keep>
        <input type="hidden" name="id" value={session.id} />
        <Field label="Titre" name="title" required maxLength={255} defaultValue={session.title} />
        <ScheduleFields session={session} rooms={rooms.data ?? []} />
        <Submit>{session.startAt ? "Enregistrer" : "Planifier la séance"}</Submit>
      </ActionForm>
    </Card>
  );
}
