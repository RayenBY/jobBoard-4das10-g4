import { ArrowRight, BookOpen, CalendarDays, UserRoundPlus } from "lucide-react";
import Link from "next/link";
import { InvitationButtons, SessionRow } from "@/components/sessions";
import { buttonStyles, Card, Empty, Meter, PageHeader, ServiceError } from "@/components/ui";
import { load } from "@/lib/api";
import { myProfile, visibleSessions } from "@/lib/data";
import { localNow } from "@/lib/dates";
import { getUser } from "@/lib/session";
import type { Course, FollowUp, LevelProgress, Profile, Survey } from "@/lib/types";

export default async function HomePage() {
  const { role } = await getUser();
  return role === "STUDENT" ? <StudentHome /> : <StaffHome />;
}

async function StudentHome() {
  const profile = await myProfile();
  const me = profile.data;
  if (!me) {
    return (
      <>
        <PageHeader title="Bienvenue sur Skilloom" />
        <ServiceError of={profile} name="Profils" />
        {!profile.error && (
          <Empty icon={UserRoundPlus} title="Commencez par votre profil">
            <p className="mb-4">Votre niveau, vos compétences et votre façon d&apos;apprendre servent à vous placer dans un groupe équilibré.</p>
            <Link href="/profile" className={buttonStyles.primary}>Créer mon profil</Link>
          </Empty>
        )}
      </>
    );
  }

  const [sessions, progress] = await Promise.all([visibleSessions(), load<LevelProgress>(`/api/gamification/students/${me.id}/level`)]);
  const now = localNow();
  const mine = sessions.data ?? [];
  const invitations = mine.filter((s) => s.status === "PLANNED" && s.participants.some((p) => p.userId === me.id && p.response === "PENDING"));
  const coming = mine
    .filter((s) => s.status === "TO_SCHEDULE" || (s.status === "PLANNED" && s.endAt! >= now))
    .sort((a, b) => (a.startAt ?? "9").localeCompare(b.startAt ?? "9"));
  const points = progress.data?.totalPoints ?? 0;

  return (
    <>
      <PageHeader title={`Bonjour ${me.firstName}`} intro={invitations.length > 0 ? "Votre groupe attend une réponse." : "Voici où vous en êtes."} />
      <div className="grid gap-5 lg:grid-cols-3">
        <div className="flex flex-col gap-5 lg:col-span-2">
          <ServiceError of={sessions} name="Séances" />
          {invitations.length > 0 && (
            <Card title="Serez-vous présent ?">
              <ul className="divide-y divide-line">
                {invitations.map((session) => (
                  <li key={session.id} className="flex flex-wrap items-center justify-between gap-3 py-2">
                    <div className="min-w-0 flex-1 basis-64"><SessionRow session={session} /></div>
                    <InvitationButtons participant={session.participants.find((p) => p.userId === me.id)!} title={session.title} />
                  </li>
                ))}
              </ul>
            </Card>
          )}
          <Card title="Prochaines séances">
            {coming.length > 0 ? (
              <ul className="divide-y divide-line">{coming.slice(0, 5).map((session) => <li key={session.id} className="py-1"><SessionRow session={session} /></li>)}</ul>
            ) : (
              <Empty icon={CalendarDays} title="Aucune séance prévue">Dès que votre tuteur publie votre groupe, la séance de lancement apparaît ici.</Empty>
            )}
          </Card>
        </div>
        <div className="flex flex-col gap-5">
          <Card title="Ma progression" action={<Link href="/ranking" className={buttonStyles.ghost}>Détails<ArrowRight className="size-4" aria-hidden="true" /></Link>}>
            <ServiceError of={progress} name="Points" />
            <p className="text-4xl font-bold tabular-nums">{points} <span className="text-base font-semibold text-soft">points</span></p>
            <p className="mt-1 mb-4 font-semibold text-amber-dark">{progress.data?.level?.name ?? "Beginner"}</p>
            <Meter percent={progress.data?.progressPercent ?? 0} label="Progression vers le niveau suivant" />
            <p className="mt-2 text-[14px] text-soft">
              {progress.data?.nextLevel ? `Encore ${progress.data.pointsToNextLevel} points avant ${progress.data.nextLevel.name}.` : progress.data ? "Vous avez atteint le dernier niveau." : "Terminez un cours pour gagner vos premiers points."}
            </p>
          </Card>
          <Card title="Mon profil" action={<Link href="/profile" className={buttonStyles.ghost}>Modifier</Link>}>
            <p className="text-soft">{me.skills.length > 0 ? `${me.skills.length} compétence${me.skills.length > 1 ? "s" : ""} : ${me.skills.map((s) => s.name).join(", ")}.` : "Ajoutez vos compétences : elles servent à former des groupes équilibrés."}</p>
          </Card>
        </div>
      </div>
    </>
  );
}

async function StaffHome() {
  const [courses, sessions, students, surveys, followUps] = await Promise.all([
    load<Course[]>("/api/courses"), visibleSessions(), load<Profile[]>("/api/profiles"), load<Survey[]>("/api/feedback/surveys"), load<FollowUp[]>("/api/feedback/groups"),
  ]);
  const now = localNow();
  const toSchedule = (sessions.data ?? []).filter((s) => s.status === "TO_SCHEDULE");
  const toClose = (sessions.data ?? []).filter((s) => s.status === "PLANNED" && s.endAt! < now);
  const coming = (sessions.data ?? []).filter((s) => s.status === "PLANNED" && s.endAt! >= now).sort((a, b) => a.startAt!.localeCompare(b.startAt!));
  const figures = [
    { href: "/courses", label: "Cours", value: courses.data?.length },
    { href: "/students", label: "Étudiants", value: students.data?.length },
    { href: "/surveys", label: "Sondages ouverts", value: surveys.data?.filter((s) => s.active).length },
    { href: "/follow-ups", label: "Groupes en difficulté", value: followUps.data?.filter((f) => f.health === "EN_DIFFICULTE").length },
  ];

  return (
    <>
      <PageHeader title="Vue d'ensemble" intro="Ce qui demande votre attention, puis ce qui arrive." />
      <ServiceError of={sessions} name="Séances" />
      <ul className="mb-5 grid grid-cols-2 overflow-hidden rounded-card border border-line bg-surface lg:grid-cols-4">
        {figures.map(({ href, label, value }) => (
          <li key={href} className="border-line odd:border-r max-lg:nth-[-n+2]:border-b lg:not-last:border-r">
            <Link href={href} className="flex flex-col p-5 transition-colors duration-150 hover:bg-primary-soft">
              <span className="text-3xl font-bold tabular-nums">{value ?? "–"}</span>
              <span className="text-[15px] text-soft">{label}</span>
            </Link>
          </li>
        ))}
      </ul>
      <div className="grid gap-5 lg:grid-cols-2">
        <Card title="À faire">
          {toSchedule.length + toClose.length > 0 ? (
            <ul className="divide-y divide-line">{[...toClose, ...toSchedule].slice(0, 8).map((session) => <li key={session.id} className="py-1"><SessionRow session={session} toClose={session.status === "PLANNED"} /></li>)}</ul>
          ) : (
            <Empty icon={BookOpen} title="Rien en attente">
              <p className="mb-3">Pour lancer des groupes, ouvrez un cours et générez-les.</p>
              <Link href="/courses" className={buttonStyles.secondary}>Voir les cours</Link>
            </Empty>
          )}
        </Card>
        <Card title="Prochaines séances">
          {coming.length > 0 ? (
            <ul className="divide-y divide-line">{coming.slice(0, 8).map((session) => <li key={session.id} className="py-1"><SessionRow session={session} /></li>)}</ul>
          ) : (
            <Empty icon={CalendarDays} title="Aucune séance planifiée">Donnez une date aux séances à planifier pour les voir ici.</Empty>
          )}
        </Card>
      </div>
    </>
  );
}
