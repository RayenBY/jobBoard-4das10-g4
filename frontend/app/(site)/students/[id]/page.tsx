import type { Metadata } from "next";
import { Award } from "lucide-react";
import { notFound } from "next/navigation";
import { ActionForm, Select, Submit } from "@/components/form";
import { Card, Empty, PageHeader, ServiceError, Tag } from "@/components/ui";
import { rewardStudent } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { shortDate } from "@/lib/dates";
import { ACTIONS, LEARNING_STYLES, levelText, reasonText } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { GameProfile, PointTransaction, Profile } from "@/lib/types";

export const metadata: Metadata = { title: "Étudiant" };

export default async function StudentPage({ params }: { params: Promise<{ id: string }> }) {
  await requireRole("TUTOR", "ADMIN");
  const id = Number((await params).id);
  if (!Number.isSafeInteger(id)) notFound();
  const [found, game, history] = await Promise.all([
    load<Profile>(`/api/profiles/${id}`), load<GameProfile>(`/api/gamification/students/${id}`),
    load<{ content: PointTransaction[] }>(`/api/gamification/students/${id}/transactions?page=0&size=8`),
  ]);
  if (found.error) return <ServiceError of={found} name="Profils" />;
  const student = found.data;
  if (!student) notFound();
  const facts = [
    ["E-mail", student.email], ["Téléphone", student.phone], ["Niveau d'études", student.academicLevel && levelText(student.academicLevel)],
    ["Façon d'apprendre", student.learningStyle && LEARNING_STYLES[student.learningStyle]],
    ["Temps disponible", student.weeklyHours !== null ? `${student.weeklyHours} h par semaine` : null],
  ].filter((fact): fact is [string, string] => Boolean(fact[1]));

  return (
    <>
      <PageHeader title={`${student.firstName} ${student.lastName}`} intro={student.bio ?? undefined} />
      <div className="grid items-start gap-5 lg:grid-cols-2">
        <Card title="Profil">
          <dl className="grid gap-3">{facts.map(([label, value]) => <div key={label} className="grid gap-x-4 sm:grid-cols-[10rem_1fr]"><dt className="text-soft">{label}</dt><dd className="min-w-0 break-words font-semibold">{value}</dd></div>)}</dl>
          <h3 className="mt-6 mb-2 font-semibold">Compétences</h3>
          <div className="flex flex-wrap gap-2">{student.skills.length > 0 ? student.skills.map((s) => <Tag key={s.skillId} tone="info">{s.name} {s.level}/5</Tag>) : <p className="text-soft">Aucune compétence indiquée.</p>}</div>
          {student.interests.length > 0 && <><h3 className="mt-5 mb-2 font-semibold">Centres d&apos;intérêt</h3><div className="flex flex-wrap gap-2">{student.interests.map((i) => <Tag key={i.id}>{i.name}</Tag>)}</div></>}
        </Card>
        <Card title="Points et badges">
          <ServiceError of={game} name="Gamification" />
          <p className="text-4xl font-bold tabular-nums">{game.data?.totalPoints ?? 0} <span className="text-base font-semibold text-soft">points · {game.data?.level?.name ?? "Beginner"}</span></p>
          {game.data && game.data.badges.length > 0 && <div className="mt-3 flex flex-wrap gap-2">{game.data.badges.map((b) => <Tag key={b.id} tone="warning"><Award className="size-3.5" aria-hidden="true" />{b.name}</Tag>)}</div>}
          <ActionForm action={rewardStudent} className="mt-5 flex flex-wrap items-end gap-3 border-t border-line pt-5">
            <input type="hidden" name="id" value={student.id} />
            <div className="min-w-56 flex-1"><Select label="Récompenser" name="actionType" required options={Object.entries(ACTIONS).map(([value, text]) => ({ value, text }))} /></div>
            <Submit>Attribuer</Submit>
          </ActionForm>
          <h3 className="mt-6 mb-1 font-semibold">Historique</h3>
          {history.data?.content.length ? <ul>{history.data.content.map((t) => <li key={t.id} className="flex justify-between gap-3 py-1.5"><span>{reasonText(t.reason)} <span className="text-[14px] text-soft">{shortDate(t.createdAt)}</span></span><span className="font-bold tabular-nums">{t.points > 0 && "+"}{t.points}</span></li>)}</ul> : <Empty icon={Award} title="Pas encore de points" />}
        </Card>
      </div>
    </>
  );
}
