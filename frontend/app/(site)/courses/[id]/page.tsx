import type { Metadata } from "next";
import { CalendarClock, CheckCheck, Pencil, Plus, Send, Sparkles, Trash2, UsersRound, X } from "lucide-react";
import Link from "next/link";
import { notFound } from "next/navigation";
import { CourseFields } from "@/components/courses";
import { ActionForm, Confirm, Field, Modal, Select, Submit } from "@/components/form";
import { buttonStyles, Card, Empty, PageHeader, Person, ServiceError, Tag } from "@/components/ui";
import { addDeadline, addMember, completeEnrollment, deleteCourse, enroll, generateGroups, publishGroup, removeMember, saveCourse, setDeadlineStatus } from "@/lib/actions/courses";
import { api, load } from "@/lib/api";
import { myProfile, namesOf, visibleSessions } from "@/lib/data";
import { shortDate, time } from "@/lib/dates";
import { DEADLINES, levelText } from "@/lib/labels";
import { getUser } from "@/lib/session";
import type { Course, Deadline, Enrollment, GroupMember, Profile, StudyGroup } from "@/lib/types";

export const metadata: Metadata = { title: "Cours" };

const CRITERIA = [
  { name: "academicLevel", label: "Niveau d'études", value: 40 },
  { name: "skills", label: "Compétences", value: 40 },
  { name: "learningStyle", label: "Façon d'apprendre", value: 20 },
  { name: "weeklyHours", label: "Temps disponible", value: 0 },
  { name: "interests", label: "Centres d'intérêt", value: 0 },
];

type GroupView = StudyGroup & { memberIds: number[]; published: boolean; kickoffId?: number; deadlines: Deadline[] };

export default async function CoursePage({ params }: { params: Promise<{ id: string }> }) {
  const courseId = Number((await params).id);
  if (!Number.isSafeInteger(courseId)) notFound();
  const { role } = await getUser();
  const [found, enrollments, groups, sessions, profile] = await Promise.all([
    load<Course>(`/api/courses/${courseId}`),
    load<Enrollment[]>(`/api/courses/${courseId}/enrollments`),
    load<StudyGroup[]>(`/api/courses/${courseId}/groups`),
    visibleSessions(),
    role === "STUDENT" ? myProfile() : null,
  ]);
  if (found.error) return <ServiceError of={found} name="Cours" />;
  const course = found.data;
  if (!course) notFound();

  // The list of enrollments is only readable by the tutor of the course and by admins
  const manages = role !== "STUDENT" && enrollments.data !== null;
  const students = enrollments.data ?? [];
  const views: GroupView[] = await Promise.all((groups.data ?? []).map(async (group) => {
    const kickoff = sessions.data?.find((s) => s.groupId === group.id && s.type === "KICKOFF");
    const [members, deadlines] = await Promise.all([
      // MS3 answers a membership change with the members of the group: an empty change reads them
      manages ? api<GroupMember[]>(`/api/groups/${group.id}/members`, "PUT", {}).catch(() => null) : null,
      load<Deadline[]>(`/api/scheduling/deadlines?groupId=${group.id}`),
    ]);
    return {
      ...group, published: kickoff !== undefined, kickoffId: kickoff?.id,
      memberIds: members?.map((m) => m.userId) ?? kickoff?.participants.map((p) => p.userId) ?? [],
      deadlines: (deadlines.data ?? []).sort((a, b) => a.dueAt.localeCompare(b.dueAt)),
    };
  }));
  const nameOf = await namesOf([...views.flatMap((v) => v.memberIds), ...(manages ? students.map((e) => e.studentId) : [])]);
  const me = profile?.data?.id;
  const myEnrollment = role === "STUDENT" ? students[0] : undefined;
  const shownGroups = role === "STUDENT" ? views.filter((v) => me !== undefined && v.memberIds.includes(me)) : views;

  return (
    <>
      <PageHeader title={course.title} intro={[course.subject, course.level && levelText(course.level)].filter(Boolean).join(" · ") || undefined}>
        {manages && (
          <>
            <Modal button={<><Pencil className="size-4" aria-hidden="true" />Modifier</>} title="Modifier le cours">
              <ActionForm action={saveCourse} className="flex flex-col gap-4" keep><CourseFields course={course} /><Submit>Enregistrer</Submit></ActionForm>
            </Modal>
            {students.length === 0 && views.length === 0 && (
              <Confirm action={deleteCourse} id={course.id} button={<><Trash2 className="size-4" aria-hidden="true" />Supprimer</>} title="Supprimer ce cours ?" text={`« ${course.title} » sera supprimé définitivement.`} confirm="Supprimer le cours" />
            )}
          </>
        )}
      </PageHeader>
      {course.description && <p className="-mt-4 mb-8 max-w-prose">{course.description}</p>}

      {role === "STUDENT" && <MyEnrollment courseId={course.id} enrollment={myEnrollment} hasProfile={me !== undefined} hasGroup={shownGroups.length > 0} />}
      {role !== "STUDENT" && !manages && <p className="mb-6 rounded-control bg-sunken p-4 text-soft">Ce cours est géré par un autre tuteur : vous pouvez le consulter, sans le modifier.</p>}

      <div className={`grid items-start gap-5 ${manages ? "xl:grid-cols-[1fr_1.35fr]" : ""}`}>
        {manages && <Students courseId={course.id} enrollments={students} nameOf={nameOf} />}
        <div id="groups" className="scroll-mt-24">
          <Card
            title={role === "STUDENT" ? "Mon groupe" : "Groupes"}
            action={manages && role === "TUTOR" && <Generate courseId={course.id} count={students.filter((e) => e.status === "ACTIVE").length} />}
          >
            <ServiceError of={groups} name="Groupes" />
            <ServiceError of={sessions} name="Séances" />
            {shownGroups.length > 0 ? (
              <ul className="flex flex-col gap-5">
                {shownGroups.map((group) => <Group key={group.id} group={group} manages={manages} nameOf={nameOf} me={me}
                  free={students.map((e) => e.studentId).filter((id) => !views.some((v) => v.memberIds.includes(id)))} />)}
              </ul>
            ) : (
              <Empty icon={UsersRound} title={role === "STUDENT" ? "Pas encore de groupe" : "Aucun groupe"}>
                {role === "STUDENT" ? "Votre groupe apparaît ici dès que votre tuteur le publie." : manages ? "Inscrivez au moins 3 étudiants, puis générez des groupes équilibrés." : "Aucun groupe n'a été créé pour ce cours."}
              </Empty>
            )}
          </Card>
        </div>
      </div>
    </>
  );
}

function MyEnrollment({ courseId, enrollment, hasProfile, hasGroup }: { courseId: number; enrollment?: Enrollment; hasProfile: boolean; hasGroup: boolean }) {
  if (!hasProfile) {
    return <div className="mb-5"><Empty icon={UsersRound} title="Créez votre profil pour vous inscrire"><Link href="/profile" className={`${buttonStyles.primary} mt-2`}>Créer mon profil</Link></Empty></div>;
  }
  if (!enrollment) {
    return (
      <div className="mb-5 flex flex-wrap items-center justify-between gap-4 rounded-card bg-ink p-5 text-white sm:p-6">
        <p className="max-w-prose">Inscrivez-vous : votre tuteur formera ensuite des groupes où les profils se complètent.</p>
        <ActionForm action={enroll}><input type="hidden" name="id" value={courseId} /><Submit>M&apos;inscrire à ce cours</Submit></ActionForm>
      </div>
    );
  }
  return (
    <p className="mb-5 flex flex-wrap items-center gap-3">
      {enrollment.status === "COMPLETED" ? <Tag tone="success">Cours validé</Tag> : <Tag tone="info">Inscrit</Tag>}
      <span className="text-soft">{enrollment.status === "COMPLETED" ? "Bravo, vos points ont été ajoutés." : hasGroup ? "Vous travaillez avec le groupe ci-dessous." : "Votre tuteur va former les groupes."}</span>
    </p>
  );
}

async function Students({ courseId, enrollments, nameOf }: { courseId: number; enrollments: Enrollment[]; nameOf: (id: number) => string }) {
  const profiles = await load<Profile[]>("/api/profiles");
  const others = (profiles.data ?? []).filter((p) => !enrollments.some((e) => e.studentId === p.id));
  return (
    <Card title={`Inscrits (${enrollments.length})`} action={others.length > 0 && (
      <Modal button={<><Plus className="size-4" aria-hidden="true" />Inscrire</>} title="Inscrire un étudiant">
        <ActionForm action={enroll} className="flex flex-col gap-4">
          <input type="hidden" name="id" value={courseId} />
          <Select label="Étudiant" name="studentId" required placeholder="Choisir un étudiant" options={others.map((p) => ({ value: p.id, text: `${p.firstName} ${p.lastName}` }))} />
          <Submit>Inscrire</Submit>
        </ActionForm>
      </Modal>
    )}>
      <ServiceError of={profiles} name="Profils" />
      {enrollments.length > 0 ? (
        <ul className="divide-y divide-line">
          {enrollments.map((enrollment) => (
            <li key={enrollment.id} className="flex min-h-16 flex-wrap items-center justify-between gap-2 py-2">
              <Link href={`/students/${enrollment.studentId}`} className="min-w-0 hover:text-primary-dark"><Person id={enrollment.studentId} name={nameOf(enrollment.studentId)} /></Link>
              {enrollment.status === "COMPLETED" ? <Tag tone="success">Validé</Tag> : (
                <Confirm action={completeEnrollment} id={enrollment.id} label={`Valider le cours pour ${nameOf(enrollment.studentId)}`} button={<><CheckCheck className="size-4" aria-hidden="true" />Valider</>}
                  title="Valider ce cours ?" text={`${nameOf(enrollment.studentId)} aura terminé le cours et recevra ses points. Cette action est définitive.`} confirm="Valider le cours" danger={false} />
              )}
            </li>
          ))}
        </ul>
      ) : <Empty icon={UsersRound} title="Aucun inscrit">Les étudiants peuvent s&apos;inscrire eux-mêmes depuis leur compte.</Empty>}
    </Card>
  );
}

function Generate({ courseId, count }: { courseId: number; count: number }) {
  if (count < 3) return <p className="text-[14px] text-soft">Génération possible dès 3 inscrits</p>;
  return (
    <Modal look="primary" button={<><Sparkles className="size-4" aria-hidden="true" />Générer</>} title="Former des groupes équilibrés">
      <ActionForm action={generateGroups} className="flex flex-col gap-5">
        <input type="hidden" name="id" value={courseId} />
        <p className="text-soft">Les profils proches sont repérés, puis répartis entre les groupes. Vous validez la proposition avant toute création.</p>
        <Field label="Nombre de groupes" name="groupCount" type="number" min={1} max={count} defaultValue={Math.max(1, Math.round(count / 4))} required hint={`${count} étudiants inscrits`} />
        <fieldset className="flex flex-col gap-1">
          <legend className="mb-2 font-semibold">Importance des critères</legend>
          {CRITERIA.map((criterion) => (
            <label key={criterion.name} className="grid min-h-11 grid-cols-[10rem_1fr] items-center gap-3 text-[15px]">
              {criterion.label}
              <input type="range" name={criterion.name} min={0} max={100} step={10} defaultValue={criterion.value} className="w-full accent-primary" />
            </label>
          ))}
        </fieldset>
        <Submit>Lancer l&apos;analyse</Submit>
      </ActionForm>
    </Modal>
  );
}

function Group({ group, manages, nameOf, me, free }: { group: GroupView; manages: boolean; nameOf: (id: number) => string; me?: number; free: number[] }) {
  return (
    <li className="overflow-hidden rounded-control border border-line">
      {/* The threads of the group: one per member */}
      <div className="flex h-2" aria-hidden="true">{group.memberIds.map((id) => <span key={id} className="flex-1" style={{ background: `var(--thread-${id % 8})` }} />)}</div>
      <div className="p-4 sm:p-5">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-3">
          <h3 className="flex items-center gap-3 text-[17px] font-bold">{group.name}{group.published ? <Tag tone="success">Publié</Tag> : <Tag tone="warning">Brouillon</Tag>}</h3>
          {manages && !group.published && group.memberIds.length > 0 && (
            <ActionForm action={publishGroup}><input type="hidden" name="id" value={group.id} /><Submit label={`Publier ${group.name}`}><Send className="size-4" aria-hidden="true" />Publier</Submit></ActionForm>
          )}
          {group.kickoffId && <Link href={`/sessions/${group.kickoffId}`} className={buttonStyles.ghost}>Séance de lancement</Link>}
        </div>
        <ul className="grid gap-x-4 sm:grid-cols-2">
          {group.memberIds.map((id) => (
            <li key={id} className="flex min-h-13 items-center justify-between gap-2">
              <Person id={id} name={nameOf(id)} detail={id === me ? "C'est vous" : undefined} />
              {manages && !group.published && (
                <ActionForm action={removeMember}>
                  <input type="hidden" name="id" value={group.id} /><input type="hidden" name="userId" value={id} />
                  <Submit look="ghost" label={`Retirer ${nameOf(id)} de ${group.name}`}><X className="size-4" aria-hidden="true" /></Submit>
                </ActionForm>
              )}
            </li>
          ))}
        </ul>
        {manages && !group.published && free.length > 0 && (
          <ActionForm action={addMember} className="mt-3 flex flex-wrap items-end gap-2">
            <input type="hidden" name="id" value={group.id} />
            <div className="min-w-56 flex-1"><Select label="Ajouter un étudiant sans groupe" name="userId" required placeholder="Choisir" options={free.map((id) => ({ value: id, text: nameOf(id) }))} /></div>
            <Submit look="secondary">Ajouter</Submit>
          </ActionForm>
        )}
        {group.published && <Deadlines group={group} manages={manages} />}
      </div>
    </li>
  );
}

function Deadlines({ group, manages }: { group: GroupView; manages: boolean }) {
  if (!manages && group.deadlines.length === 0) return null;
  return (
    <div className="mt-4 border-t border-line pt-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h4 className="flex items-center gap-2 font-semibold"><CalendarClock className="size-5 text-primary" aria-hidden="true" />Échéances</h4>
        {manages && (
          <Modal look="ghost" button={<><Plus className="size-4" aria-hidden="true" />Ajouter</>} label={`Ajouter une échéance à ${group.name}`} title={`Échéance pour ${group.name}`}>
            <ActionForm action={addDeadline} className="flex flex-col gap-4">
              <input type="hidden" name="groupId" value={group.id} /><input type="hidden" name="courseId" value={group.course.id} />
              <Field label="À rendre" name="title" required maxLength={255} />
              <Field label="Date limite" name="dueAt" type="datetime-local" required />
              <Submit>Ajouter l&apos;échéance</Submit>
            </ActionForm>
          </Modal>
        )}
      </div>
      <ul>
        {group.deadlines.map((deadline) => (
          <li key={deadline.id} className="flex min-h-12 flex-wrap items-center justify-between gap-2">
            <span><strong className="font-semibold">{deadline.title}</strong> <span className="text-[14px] text-soft">{shortDate(deadline.dueAt)}, {time(deadline.dueAt)}</span></span>
            {manages && deadline.status === "OPEN" ? (
              <ActionForm action={setDeadlineStatus} className="flex gap-1">
                <input type="hidden" name="id" value={deadline.id} />
                <Submit look="ghost" name="status" value="MET" label={`Rendu : ${deadline.title}`}>Rendu</Submit>
                <Submit look="ghost" name="status" value="MISSED" label={`Manqué : ${deadline.title}`}>Manqué</Submit>
              </ActionForm>
            ) : <Tag tone={DEADLINES[deadline.status].tone}>{DEADLINES[deadline.status].text}</Tag>}
          </li>
        ))}
      </ul>
    </div>
  );
}
