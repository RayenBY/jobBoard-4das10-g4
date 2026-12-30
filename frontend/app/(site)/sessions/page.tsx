import type { Metadata } from "next";
import { CalendarDays, Clock, Plus, Trash2 } from "lucide-react";
import { ActionForm, Confirm, Field, Modal, Select, Submit } from "@/components/form";
import { ScheduleFields } from "@/components/schedule-fields";
import { SessionRow } from "@/components/sessions";
import { Card, Empty, PageHeader, ServiceError } from "@/components/ui";
import { addAvailability, createSession, removeAvailability } from "@/lib/actions/sessions";
import { load } from "@/lib/api";
import { myProfile, type SessionWithPeople, visibleSessions } from "@/lib/data";
import { localNow } from "@/lib/dates";
import { DAYS, SESSION_TYPES } from "@/lib/labels";
import { getUser } from "@/lib/session";
import type { Availability, Course, Day, Room } from "@/lib/types";

export const metadata: Metadata = { title: "Séances" };

export default async function SessionsPage() {
  const { role } = await getUser();
  const sessions = await visibleSessions();
  const all = sessions.data ?? [];
  const now = localNow();
  const isPast = (s: SessionWithPeople) => s.status === "DONE" || s.status === "CANCELLED" || (s.endAt !== null && s.endAt < now);
  const byDate = (a: SessionWithPeople, b: SessionWithPeople) => (a.startAt ?? "").localeCompare(b.startAt ?? "");
  const lists = [
    { title: "À planifier", items: all.filter((s) => s.status === "TO_SCHEDULE") },
    { title: "À venir", items: all.filter((s) => s.status === "PLANNED" && !isPast(s)).sort(byDate) },
    { title: "Passées", items: all.filter(isPast).sort((a, b) => byDate(b, a)) },
  ].filter((list) => list.items.length > 0);
  const kickoffs = all.filter((s) => s.type === "KICKOFF" && s.participants.length > 0);

  return (
    <>
      <PageHeader title="Séances" intro={role === "STUDENT" ? "Les rendez-vous de vos groupes, et vos disponibilités." : "Planifiez les séances des groupes publiés."}>
        {role !== "STUDENT" && kickoffs.length > 0 && <NewSession kickoffs={kickoffs} />}
      </PageHeader>
      <ServiceError of={sessions} name="Séances" />
      <div className={`grid items-start gap-5 ${role === "STUDENT" ? "xl:grid-cols-[1.5fr_1fr]" : ""}`}>
        <div className="flex flex-col gap-5">
          {lists.map((list) => (
            <Card key={list.title} title={list.title}>
              <ul className="divide-y divide-line">{list.items.map((session) => <li key={session.id} className="py-1"><SessionRow session={session} toClose={role !== "STUDENT" && session.status === "PLANNED" && isPast(session)} /></li>)}</ul>
            </Card>
          ))}
          {lists.length === 0 && !sessions.error && (
            <Empty icon={CalendarDays} title="Aucune séance">{role === "STUDENT" ? "Votre première séance apparaît quand votre tuteur publie votre groupe." : "Publiez un groupe depuis son cours : sa séance de lancement est créée automatiquement."}</Empty>
          )}
        </div>
        {role === "STUDENT" && <MyAvailabilities />}
      </div>
    </>
  );
}

async function NewSession({ kickoffs }: { kickoffs: SessionWithPeople[] }) {
  const [rooms, courses] = await Promise.all([load<Room[]>("/api/scheduling/rooms"), load<Course[]>("/api/courses")]);
  const courseOf = (id: number) => courses.data?.find((c) => c.id === id)?.title ?? `Cours ${id}`;
  return (
    <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Nouvelle séance</>} title="Nouvelle séance">
      <ActionForm action={createSession} className="flex flex-col gap-4">
        <Select label="Groupe" name="kickoffId" required placeholder="Choisir un groupe publié" options={kickoffs.map((k) => ({ value: k.id, text: `${k.title.replace("Kickoff - ", "")} · ${courseOf(k.courseId)}` }))} />
        <Field label="Titre" name="title" required maxLength={255} />
        <Select label="Type" name="type" required options={Object.entries(SESSION_TYPES).filter(([type]) => type !== "KICKOFF").map(([value, text]) => ({ value, text }))} />
        <ScheduleFields rooms={rooms.data ?? []} />
        <Submit>Créer la séance</Submit>
      </ActionForm>
    </Modal>
  );
}

async function MyAvailabilities() {
  const profile = await myProfile();
  if (!profile.data) return null;
  const days = Object.keys(DAYS);
  const free = await load<Availability[]>(`/api/scheduling/availabilities?userId=${profile.data.id}`);
  const slots = (free.data ?? []).sort((a, b) => days.indexOf(a.dayOfWeek) - days.indexOf(b.dayOfWeek) || a.startTime.localeCompare(b.startTime));
  return (
    <Card title="Mes disponibilités">
      <ServiceError of={free} name="Disponibilités" />
      {slots.length > 0 ? (
        <ul className="divide-y divide-line">
          {slots.map((slot) => {
            const label = `${DAYS[slot.dayOfWeek]}, ${slot.startTime.slice(0, 5)} – ${slot.endTime.slice(0, 5)}`;
            return (
              <li key={slot.id} className="flex items-center justify-between gap-2 py-1">
                <span className="tabular-nums">{label}</span>
                <Confirm action={removeAvailability} id={slot.id} label={`Retirer ${label}`} button={<Trash2 className="size-4" aria-hidden="true" />} title="Retirer ce créneau ?" text={`${label} ne sera plus proposé à votre groupe.`} confirm="Retirer" />
              </li>
            );
          })}
        </ul>
      ) : <Empty icon={Clock} title="Aucun créneau">Indiquez quand vous êtes libre : votre tuteur choisit une heure qui convient à tout le groupe.</Empty>}
      <ActionForm action={addAvailability} className="mt-5 grid grid-cols-2 gap-4 border-t border-line pt-5">
        <div className="col-span-2"><Select label="Jour" name="dayOfWeek" required options={days.map((day) => ({ value: day, text: DAYS[day as Day] }))} /></div>
        <Field label="De" name="startTime" type="time" required />
        <Field label="À" name="endTime" type="time" required />
        <div className="col-span-2"><Submit look="secondary">Ajouter ce créneau</Submit></div>
      </ActionForm>
    </Card>
  );
}
