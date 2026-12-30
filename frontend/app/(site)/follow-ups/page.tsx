import type { Metadata } from "next";
import { HeartPulse, Pencil, Plus, Trash2 } from "lucide-react";
import { ActionForm, Confirm, Field, Modal, Select, Submit, TextArea } from "@/components/form";
import { Card, Empty, PageHeader, ServiceError, Tag } from "@/components/ui";
import { createFollowUp, deleteFollowUp, updateFollowUp } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { HEALTH } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { FollowUp, TeamEntry } from "@/lib/types";

export const metadata: Metadata = { title: "Suivi des groupes" };

const health = Object.entries(HEALTH).map(([value, { text }]) => ({ value, text }));

export default async function FollowUpsPage() {
  await requireRole("TUTOR", "ADMIN");
  // The teams are only suggestions for the form: the page works without them
  const [followUps, ranking] = await Promise.all([load<FollowUp[]>("/api/feedback/groups"), load<TeamEntry[]>("/api/gamification/teams/leaderboard")]);
  const list = followUps.data ?? [];
  const teams = ranking.data ?? [];
  const order = ["EN_DIFFICULTE", "A_SURVEILLER", "SAIN"];
  return (
    <>
      <PageHeader title="Suivi des groupes" intro="Notez comment va chaque groupe, pour aider en premier ceux qui en ont besoin.">
        <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Nouveau suivi</>} title="Nouveau suivi">
          <ActionForm action={createFollowUp} className="flex flex-col gap-4">
            <Field label="Nom du groupe" name="groupName" required maxLength={255} />
            <Field label="Identifiant de l'équipe" name="groupId" type="number" min={1} step={1} required list="teams" hint={teams.length > 0 ? "Un nombre. Les équipes existantes sont proposées dans la liste." : "Un nombre : celui de l'équipe dans Gamification."} />
            <datalist id="teams">{teams.map((team) => <option key={team.teamId} value={team.teamId}>{team.name}</option>)}</datalist>
            <Select label="État de santé" name="health" required defaultValue="SAIN" options={health} />
            <TextArea label="Note du tuteur" name="teacherNote" maxLength={1000} hint="1000 caractères maximum." />
            <Submit>Créer le suivi</Submit>
          </ActionForm>
        </Modal>
      </PageHeader>
      <ServiceError of={followUps} name="Suivi" />
      {list.length > 0 ? (
        <ul className="grid gap-5 md:grid-cols-2">
          {[...list].sort((a, b) => order.indexOf(a.health) - order.indexOf(b.health)).map((f) => (
            <li key={f.id}>
              <Card title={f.groupName} action={<Tag tone={HEALTH[f.health].tone}>{HEALTH[f.health].text}</Tag>} className="h-full">
                <p className={`max-w-prose whitespace-pre-line ${f.teacherNote ? "" : "text-soft"}`}>{f.teacherNote || "Aucune note."}</p>
                <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-line pt-3">
                  <span className="text-soft">Équipe {f.groupId} · <strong className="font-semibold text-ink tabular-nums">{f.teamPoints}</strong> points</span>
                  <span className="flex">
                    <Modal look="ghost" button={<><Pencil className="size-4" aria-hidden="true" />Modifier</>} label={`Modifier le suivi de ${f.groupName}`} title={f.groupName}>
                      <ActionForm action={updateFollowUp} className="flex flex-col gap-4" keep>
                        <input type="hidden" name="id" value={f.id} /><input type="hidden" name="groupName" value={f.groupName} />
                        <Select label="État de santé" name="health" required defaultValue={f.health} options={health} />
                        <TextArea label="Note du tuteur" name="teacherNote" maxLength={1000} defaultValue={f.teacherNote ?? ""} />
                        <Submit>Enregistrer</Submit>
                      </ActionForm>
                    </Modal>
                    <Confirm action={deleteFollowUp} id={f.id} label={`Supprimer le suivi de ${f.groupName}`} button={<Trash2 className="size-4" aria-hidden="true" />} title="Supprimer ce suivi ?" text="La note sera perdue. Le groupe et ses points ne changent pas." confirm="Supprimer" />
                  </span>
                </div>
              </Card>
            </li>
          ))}
        </ul>
      ) : !followUps.error && <Empty icon={HeartPulse} title="Aucun suivi">Ajoutez le premier groupe avec le bouton Nouveau suivi.</Empty>}
    </>
  );
}
