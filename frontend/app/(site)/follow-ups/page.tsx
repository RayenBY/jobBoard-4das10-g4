import type { Metadata } from "next";
import { HeartPulse, Pencil, Plus, Trash2 } from "lucide-react";
import { ActionForm, Confirm, Modal, Select, Submit, TextArea } from "@/components/form";
import { Card, Empty, PageHeader, ServiceError, Tag } from "@/components/ui";
import { deleteFollowUp, saveFollowUp } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { HEALTH } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { FollowUp, TeamEntry } from "@/lib/types";

export const metadata: Metadata = { title: "Suivi des groupes" };

const health = Object.entries(HEALTH).map(([value, { text }]) => ({ value, text }));

export default async function FollowUpsPage() {
  await requireRole("TUTOR", "ADMIN");
  const [followUps, teams] = await Promise.all([load<FollowUp[]>("/api/feedback/groups"), load<TeamEntry[]>("/api/gamification/teams/leaderboard")]);
  const list = followUps.data ?? [];
  const order = ["EN_DIFFICULTE", "A_SURVEILLER", "SAIN"];
  const free = (teams.data ?? []).filter((team) => !list.some((f) => f.groupId === team.teamId));
  return (
    <>
      <PageHeader title="Suivi des groupes" intro="Notez comment va chaque groupe, pour aider en premier ceux qui en ont besoin.">
        {free.length > 0 && (
          <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Suivre un groupe</>} title="Suivre un groupe">
            <ActionForm action={saveFollowUp} className="flex flex-col gap-4">
              <Select label="Groupe" name="groupId" required placeholder="Choisir un groupe publié" options={free.map((t) => ({ value: t.teamId, text: t.name }))} />
              <Select label="État" name="health" required options={health} />
              <TextArea label="Note" name="teacherNote" maxLength={1000} />
              <Submit>Enregistrer</Submit>
            </ActionForm>
          </Modal>
        )}
      </PageHeader>
      <ServiceError of={followUps} name="Suivi" />
      <ServiceError of={teams} name="Équipes" />
      {list.length > 0 ? (
        <ul className="grid gap-5 md:grid-cols-2">
          {[...list].sort((a, b) => order.indexOf(a.health) - order.indexOf(b.health)).map((f) => (
            <li key={f.id}>
              <Card title={f.groupName} action={<Tag tone={HEALTH[f.health].tone}>{HEALTH[f.health].text}</Tag>} className="h-full">
                <p className={`max-w-prose whitespace-pre-line ${f.teacherNote ? "" : "text-soft"}`}>{f.teacherNote || "Aucune note."}</p>
                <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-line pt-3">
                  <span className="text-soft">{f.teamPoints} points d&apos;équipe</span>
                  <span className="flex">
                    <Modal look="ghost" button={<><Pencil className="size-4" aria-hidden="true" />Modifier</>} label={`Modifier le suivi de ${f.groupName}`} title={f.groupName}>
                      <ActionForm action={saveFollowUp} className="flex flex-col gap-4" keep>
                        <input type="hidden" name="id" value={f.id} /><input type="hidden" name="groupId" value={f.groupId} /><input type="hidden" name="groupName" value={f.groupName} />
                        <Select label="État" name="health" required defaultValue={f.health} options={health} />
                        <TextArea label="Note" name="teacherNote" maxLength={1000} defaultValue={f.teacherNote ?? ""} />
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
      ) : !followUps.error && <Empty icon={HeartPulse} title="Aucun suivi">{free.length > 0 ? "Commencez par un groupe publié avec le bouton Suivre un groupe." : "Publiez d'abord un groupe depuis son cours."}</Empty>}
    </>
  );
}
