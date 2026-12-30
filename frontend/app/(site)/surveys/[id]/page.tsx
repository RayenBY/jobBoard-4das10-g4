import type { Metadata } from "next";
import { CircleCheckBig, Lock, MessageSquareText, Trash2 } from "lucide-react";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ActionForm, Confirm, Submit, TextArea } from "@/components/form";
import { ScoreField } from "@/components/score-field";
import { buttonStyles, Card, Empty, PageHeader, ServiceError, Tag } from "@/components/ui";
import { answerSurvey, closeSurvey, deleteResponse } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { answeredSurveys } from "@/lib/data";
import { getUser } from "@/lib/session";
import type { Survey, SurveyResponse, SurveyStats } from "@/lib/types";

export const metadata: Metadata = { title: "Sondage" };

export default async function SurveyPage({ params }: { params: Promise<{ id: string }> }) {
  const id = Number((await params).id);
  if (!Number.isSafeInteger(id)) notFound();
  const { role } = await getUser();
  const found = await load<Survey>(`/api/feedback/surveys/${id}`);
  if (found.error) return <ServiceError of={found} name="Sondages" />;
  const survey = found.data;
  if (!survey) notFound();

  return (
    <>
      <PageHeader title={survey.title} intro={survey.active ? undefined : "Ce sondage est fermé."}>
        <Link href="/surveys" className={buttonStyles.secondary}>Tous les sondages</Link>
        {role !== "STUDENT" && survey.active && (
          <Confirm action={closeSurvey} id={survey.id} look="primary" button={<><Lock className="size-4" aria-hidden="true" />Fermer</>} title="Fermer ce sondage ?" text="Plus personne ne pourra répondre. La note moyenne est envoyée au classement des équipes." confirm="Fermer le sondage" danger={false} />
        )}
      </PageHeader>
      {role === "STUDENT" ? <Answer survey={survey} done={(await answeredSurveys()).has(id)} /> : <Results id={id} />}
    </>
  );
}

function Answer({ survey, done }: { survey: Survey; done: boolean }) {
  if (done) return <Empty icon={CircleCheckBig} title="Votre réponse est envoyée">Merci. Elle est anonyme et aide votre tuteur à suivre le groupe.</Empty>;
  if (!survey.active) return <Empty icon={Lock} title="Ce sondage n'accepte plus de réponse" />;
  return (
    <Card className="max-w-2xl">
      <ActionForm action={answerSurvey} className="flex flex-col gap-6">
        <input type="hidden" name="id" value={survey.id} />
        <ScoreField />
        <TextArea label="Commentaire" name="comment" maxLength={1000} hint="Facultatif. Votre nom n'est pas enregistré." />
        <div><Submit>Envoyer ma réponse</Submit></div>
      </ActionForm>
    </Card>
  );
}

async function Results({ id }: { id: number }) {
  const [stats, responses] = await Promise.all([load<SurveyStats>(`/api/feedback/surveys/${id}/stats`), load<SurveyResponse[]>(`/api/feedback/surveys/${id}/responses`)]);
  const list = responses.data ?? [];
  return (
    <div className="grid items-start gap-5 lg:grid-cols-[1fr_1.6fr]">
      <Card title="Résultat">
        <ServiceError of={stats} name="Résultat" />
        <p className="text-4xl font-bold tabular-nums">{list.length > 0 && stats.data ? stats.data.averageScore.toLocaleString("fr-FR", { maximumFractionDigits: 1 }) : "–"}<span className="text-base font-semibold text-soft"> / 5</span></p>
        <p className="mb-4 text-soft">{list.length} réponse{list.length > 1 ? "s" : ""}</p>
        <ul className="flex flex-col gap-2">
          {[5, 4, 3, 2, 1].map((score) => {
            const count = list.filter((r) => r.score === score).length;
            return (
              <li key={score} className="grid grid-cols-[4.5rem_1fr_1.5rem] items-center gap-3 text-[14px] tabular-nums">
                <span>Note {score}</span>
                <span className="h-2.5 overflow-hidden rounded-full bg-sunken" aria-hidden="true"><span className="block h-full rounded-full bg-primary" style={{ width: `${list.length ? (count / list.length) * 100 : 0}%` }} /></span>
                <span className="text-right font-semibold">{count}</span>
              </li>
            );
          })}
        </ul>
      </Card>
      <Card title="Réponses anonymes">
        <ServiceError of={responses} name="Réponses" />
        {list.length > 0 ? (
          <ul className="divide-y divide-line">
            {list.map((response) => (
              <li key={response.id} className="flex items-start justify-between gap-3 py-3">
                <div><Tag tone={response.score >= 4 ? "success" : response.score === 3 ? "warning" : "danger"}>{response.score} / 5</Tag><p className={`mt-1.5 max-w-prose break-words ${response.comment ? "" : "text-soft"}`}>{response.comment || "Sans commentaire"}</p></div>
                <ConfirmDelete surveyId={id} response={response} />
              </li>
            ))}
          </ul>
        ) : <Empty icon={MessageSquareText} title="Pas encore de réponse">Les étudiants du groupe voient ce sondage dans leur menu Sondages.</Empty>}
      </Card>
    </div>
  );
}

function ConfirmDelete({ surveyId, response }: { surveyId: number; response: SurveyResponse }) {
  async function remove(...[state, data]: Parameters<typeof deleteResponse>) {
    "use server";
    data.set("surveyId", String(surveyId));
    return deleteResponse(state, data);
  }
  return <Confirm action={remove} id={response.id} label={`Supprimer la réponse notée ${response.score}`} button={<Trash2 className="size-4" aria-hidden="true" />} title="Supprimer cette réponse ?" text="Elle ne comptera plus dans la moyenne. Cette action est définitive." confirm="Supprimer" />;
}
