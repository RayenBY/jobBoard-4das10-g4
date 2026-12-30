import type { Metadata } from "next";
import { MessageSquareText, Plus } from "lucide-react";
import { ActionForm, Field, Modal, Select, Submit } from "@/components/form";
import { Card, Empty, PageHeader, RowLink, ServiceError, Tag } from "@/components/ui";
import { createSurvey } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { answeredSurveys, groupOfSurvey, visibleSessions } from "@/lib/data";
import { shortDate } from "@/lib/dates";
import { getUser } from "@/lib/session";
import type { Survey } from "@/lib/types";

export const metadata: Metadata = { title: "Sondages" };

export default async function SurveysPage() {
  const { role } = await getUser();
  const student = role === "STUDENT";
  const [surveys, sessions, answered] = await Promise.all([load<Survey[]>("/api/feedback/surveys"), visibleSessions(), answeredSurveys()]);
  const myGroups = new Set((sessions.data ?? []).map((s) => s.groupId));
  // A student sees the general surveys and those of their own groups
  const shown = (surveys.data ?? [])
    .filter((s) => { const group = groupOfSurvey(s.groupName); return !student || group === null || myGroups.has(group); })
    .sort((a, b) => b.id - a.id);
  const lists = [
    { title: student ? "À vous de répondre" : "Ouverts", items: shown.filter((s) => s.active && !(student && answered.has(s.id))) },
    { title: student ? "Répondus ou fermés" : "Fermés", items: shown.filter((s) => !s.active || (student && answered.has(s.id))) },
  ].filter((list) => list.items.length > 0);
  const kickoffs = (sessions.data ?? []).filter((s) => s.type === "KICKOFF");

  return (
    <>
      <PageHeader title="Sondages" intro={student ? "Vos réponses sont anonymes : votre tuteur ne voit que la note et le commentaire." : "Un sondage s'ouvre tout seul quand une séance se termine. Le fermer envoie un bonus à l'équipe."}>
        {!student && (
          <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Nouveau sondage</>} title="Nouveau sondage">
            <ActionForm action={createSurvey} className="flex flex-col gap-4">
              <Field label="Question" name="title" required maxLength={255} />
              <Select label="Pour" name="groupId" placeholder="Tous les étudiants" options={kickoffs.map((k) => ({ value: k.groupId, text: k.title.replace("Kickoff - ", "") }))} />
              <Submit>Ouvrir le sondage</Submit>
            </ActionForm>
          </Modal>
        )}
      </PageHeader>
      <ServiceError of={surveys} name="Sondages" />
      <div className="flex flex-col gap-5">
        {lists.map((list) => (
          <Card key={list.title} title={list.title}>
            <ul className="divide-y divide-line">
              {list.items.map((survey) => (
                <li key={survey.id} className="py-1">
                  <RowLink href={`/surveys/${survey.id}`}>
                    <span className="min-w-0"><span className="block font-semibold">{survey.title}</span><span className="block text-[14px] text-soft">{survey.createdAt ? `Ouvert le ${shortDate(survey.createdAt)}` : "Date inconnue"}</span></span>
                    {student && answered.has(survey.id) ? <Tag tone="success">Répondu</Tag> : survey.active ? <Tag tone="info">Ouvert</Tag> : <Tag>Fermé</Tag>}
                  </RowLink>
                </li>
              ))}
            </ul>
          </Card>
        ))}
        {lists.length === 0 && !surveys.error && <Empty icon={MessageSquareText} title="Aucun sondage">{student ? "Un sondage s'ouvre après chaque séance de votre groupe." : "Terminez une séance, ou ouvrez un sondage vous-même."}</Empty>}
      </div>
    </>
  );
}
