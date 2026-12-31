import type { Metadata } from "next";
import { Suspense } from "react";
import { Award, Trash2, Wrench } from "lucide-react";
import { ActionForm, Confirm, Field, Select, Submit, TextArea } from "@/components/form";
import { Card, Empty, PageHeader, ServiceError, Tag } from "@/components/ui";
import { addSkill, removeSkill, saveInterests, saveProfile } from "@/lib/actions/profile";
import { load } from "@/lib/api";
import { myProfile } from "@/lib/data";
import { ACADEMIC_LEVELS, LEARNING_STYLES, levelText } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { Profile, Progress, Tag as CatalogueItem } from "@/lib/types";

export const metadata: Metadata = { title: "Mon profil" };

export default async function ProfilePage() {
  await requireRole("STUDENT");
  const profile = await myProfile();
  if (profile.error) return <><PageHeader title="Mon profil" /><ServiceError of={profile} name="Profils" /></>;
  const me = profile.data;
  return (
    <>
      <PageHeader title={me ? "Mon profil" : "Créer mon profil"} intro="Ces informations servent à vous placer dans un groupe où les profils se complètent." />
      <div className={`grid items-start gap-5 ${me ? "xl:grid-cols-[1.2fr_1fr]" : "max-w-3xl"}`}>
        <Card title="Mes informations"><ProfileForm me={me} /></Card>
        {me && (
          <div className="flex flex-col gap-5">
            {/* Apart: a slow Gamification does not delay the profile */}
            <Suspense fallback={<Card title="Ma progression"><p className="text-soft">Chargement des points…</p></Card>}><MyProgress id={me.id} /></Suspense>
            <Skills me={me} /><Interests me={me} />
          </div>
        )}
      </div>
    </>
  );
}

function ProfileForm({ me }: { me: Profile | null }) {
  const levels = me?.academicLevel && !ACADEMIC_LEVELS.includes(me.academicLevel) ? [me.academicLevel, ...ACADEMIC_LEVELS] : ACADEMIC_LEVELS;
  return (
    <ActionForm action={saveProfile} className="flex flex-col gap-4" keep>
      {me && <input type="hidden" name="id" value={me.id} />}
      <div className="grid gap-4 sm:grid-cols-2">
        <Field label="Prénom" name="firstName" autoComplete="given-name" required maxLength={50} defaultValue={me?.firstName} />
        <Field label="Nom" name="lastName" autoComplete="family-name" required maxLength={50} defaultValue={me?.lastName} />
        <Field label="E-mail" name="email" type="email" autoComplete="email" required defaultValue={me?.email} />
        <Field label="Téléphone" name="phone" type="tel" autoComplete="tel" maxLength={20} defaultValue={me?.phone ?? ""} />
        <Select label="Niveau d'études" name="academicLevel" placeholder="Non précisé" defaultValue={me?.academicLevel ?? ""} options={levels.map((level) => ({ value: level, text: levelText(level) }))} />
        <Field label="Heures disponibles par semaine" name="weeklyHours" type="number" min={0} max={168} defaultValue={me?.weeklyHours ?? ""} />
      </div>
      <Select label="Façon d'apprendre" name="learningStyle" placeholder="Non précisée" defaultValue={me?.learningStyle ?? ""} options={Object.entries(LEARNING_STYLES).map(([value, text]) => ({ value, text }))} />
      <TextArea label="Présentation" name="bio" maxLength={500} defaultValue={me?.bio ?? ""} hint="Visible par les membres de votre groupe." />
      <input type="hidden" name="avatarUrl" value={me?.avatarUrl ?? ""} />
      <div><Submit>{me ? "Enregistrer" : "Créer mon profil"}</Submit></div>
    </ActionForm>
  );
}

/** Asked to MS2, which calls Gamification (synchronous call, OpenFeign). */
async function MyProgress({ id }: { id: number }) {
  const progress = await load<Progress>(`/api/profiles/${id}/progress`);
  return (
    <Card title="Ma progression">
      <ServiceError of={progress} name="Points" />
      {progress.data && (
        <>
          <p className="text-4xl font-bold tabular-nums">{progress.data.totalPoints} <span className="text-base font-semibold text-soft">points · {progress.data.level ?? "Beginner"}</span></p>
          {progress.data.badges.length > 0 ? (
            <div className="mt-3 flex flex-wrap gap-2">{progress.data.badges.map((badge) => <Tag key={badge} tone="warning"><Award className="size-3.5" aria-hidden="true" />{badge}</Tag>)}</div>
          ) : <p className="mt-2 text-soft">Pas encore de badge.</p>}
        </>
      )}
    </Card>
  );
}

const SKILL_LEVELS = ["Débutant", "Élémentaire", "Intermédiaire", "Avancé", "Expert"];

async function Skills({ me }: { me: Profile }) {
  const all = await load<CatalogueItem[]>("/api/skills");
  return (
    <Card title="Mes compétences">
      <ServiceError of={all} name="Compétences" />
      {me.skills.length > 0 ? (
        <ul className="divide-y divide-line">
          {me.skills.map((skill) => (
            <li key={skill.skillId} className="flex items-center justify-between gap-3 py-1.5">
              <span><span className="block font-semibold">{skill.name}</span><span className="text-[14px] text-soft">{SKILL_LEVELS[skill.level - 1]}{skill.yearsOfPractice > 0 && `, ${skill.yearsOfPractice} an${skill.yearsOfPractice > 1 ? "s" : ""} de pratique`}</span></span>
              <Confirm action={removeSkill} id={skill.skillId} label={`Retirer ${skill.name}`} button={<Trash2 className="size-4" aria-hidden="true" />} title={`Retirer ${skill.name} ?`} text="Cette compétence ne comptera plus pour former votre groupe." confirm="Retirer" />
            </li>
          ))}
        </ul>
      ) : <Empty icon={Wrench} title="Aucune compétence">Ajoutez au moins ce que vous savez déjà faire, même à un niveau débutant.</Empty>}
      <ActionForm action={addSkill} className="mt-5 grid grid-cols-2 gap-4 border-t border-line pt-5">
        <div className="col-span-2"><Select label="Compétence" name="skillId" required placeholder="Choisir" options={(all.data ?? []).map((s) => ({ value: s.id, text: s.category ? `${s.name} (${s.category})` : s.name }))} /></div>
        <Select label="Niveau" name="level" required options={SKILL_LEVELS.map((text, i) => ({ value: i + 1, text }))} />
        <Field label="Années de pratique" name="yearsOfPractice" type="number" min={0} max={80} defaultValue={0} />
        <div className="col-span-2"><Submit look="secondary">Ajouter</Submit></div>
      </ActionForm>
    </Card>
  );
}

async function Interests({ me }: { me: Profile }) {
  const all = await load<CatalogueItem[]>("/api/interests");
  const mine = new Set(me.interests.map((i) => i.id));
  return (
    <Card title="Mes centres d'intérêt">
      <ServiceError of={all} name="Centres d'intérêt" />
      <ActionForm action={saveInterests} keep>
        <fieldset>
          <legend className="sr-only">Choisissez vos centres d&apos;intérêt</legend>
          <div className="mb-5 flex flex-wrap gap-2">
            {(all.data ?? []).map((interest) => (
              <label key={interest.id} className="flex min-h-11 cursor-pointer items-center gap-2 rounded-control border border-line-strong px-3 text-[15px] transition-colors duration-150 hover:border-primary has-checked:border-primary has-checked:bg-primary-soft has-checked:font-semibold has-checked:text-primary-dark">
                <input type="checkbox" name="interest" value={interest.id} defaultChecked={mine.has(interest.id)} className="size-4 accent-primary" />{interest.name}
              </label>
            ))}
          </div>
        </fieldset>
        <Submit look="secondary">Enregistrer mes choix</Submit>
      </ActionForm>
    </Card>
  );
}
