import type { Metadata } from "next";
import { LoaderCircle } from "lucide-react";
import Link from "next/link";
import { notFound } from "next/navigation";
import { AutoRefresh } from "@/components/auto-refresh";
import { ActionForm, Submit } from "@/components/form";
import { buttonStyles, Card, PageHeader, Person, ServiceError } from "@/components/ui";
import { createGroups } from "@/lib/actions/courses";
import { load } from "@/lib/api";
import { namesOf } from "@/lib/data";
import { clusterText } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { Assignment, Cluster, GenerationStatus } from "@/lib/types";

export const metadata: Metadata = { title: "Proposition de groupes" };

export default async function GenerationPage({ params }: { params: Promise<{ id: string; requestId: string }> }) {
  await requireRole("TUTOR");
  const { id, requestId } = await params;
  const [courseId, request] = [Number(id), Number(requestId)];
  if (!Number.isSafeInteger(courseId) || !Number.isSafeInteger(request)) notFound();
  const generation = await load<GenerationStatus>(`/api/group-generation-requests/${request}`);
  const back = <Link href={`/courses/${courseId}`} className={buttonStyles.secondary}>Revenir au cours</Link>;

  if (generation.error) return <><PageHeader title="Proposition de groupes">{back}</PageHeader><ServiceError of={generation} name="Génération" /></>;
  const run = generation.data;
  if (!run) notFound();

  if (run.status === "FAILED") {
    return <><PageHeader title="L'analyse n'a pas abouti" intro="Aucun groupe n'a été créé. Vérifiez que les étudiants ont un profil complet, puis relancez depuis le cours.">{back}</PageHeader>{run.errorMessage && <p className="rounded-control bg-sunken p-4 text-soft">{run.errorMessage}</p>}</>;
  }
  if (run.status !== "DONE") {
    return (
      <>
        <AutoRefresh />
        <PageHeader title="Analyse des profils en cours" intro="Le service de clustering compare les étudiants. Cette page se met à jour toute seule." />
        <p role="status" className="flex items-center gap-3 font-semibold"><LoaderCircle className="size-6 animate-spin text-primary" aria-hidden="true" />Recherche des profils proches…</p>
      </>
    );
  }

  const [answer, clusters] = await Promise.all([
    load<{ assignments: Assignment[] }>(`/api/group-generation-requests/${request}/assignments`),
    load<Cluster[]>(`/api/ml-clustering/runs/${encodeURIComponent(run.runId)}/clusters`),
  ]);
  const assignments = answer.data?.assignments ?? [];
  const nameOf = await namesOf(assignments.map((a) => a.userId));
  const labelOf = (index: number) => clusterText(clusters.data?.find((c) => c.clusterIndex === index)?.label ?? `Profil ${index + 1}`);
  const groups = [...new Set(assignments.map((a) => a.groupIndex))].sort((a, b) => a - b);
  const kinds = [...new Set(assignments.map((a) => a.clusterIndex))].sort((a, b) => a - b);

  return (
    <>
      <PageHeader title="Proposition de groupes" intro="Chaque couleur est un type de profil. Un groupe équilibré tisse plusieurs couleurs ensemble.">
        {back}
        <ActionForm action={createGroups}>
          <input type="hidden" name="id" value={request} /><input type="hidden" name="courseId" value={courseId} />
          <Submit>Créer ces {groups.length} groupes</Submit>
        </ActionForm>
      </PageHeader>
      <ServiceError of={answer} name="Proposition" />
      <ul className="mb-6 flex flex-wrap gap-x-6 gap-y-2" aria-label="Types de profil">
        {kinds.map((kind) => (
          <li key={kind} className="flex items-center gap-2 text-[15px]"><span className="size-4 rounded" style={{ background: `var(--thread-${kind % 8})` }} aria-hidden="true" />{labelOf(kind)}</li>
        ))}
      </ul>
      <ul className="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
        {groups.map((group) => {
          const members = assignments.filter((a) => a.groupIndex === group).sort((a, b) => a.clusterIndex - b.clusterIndex);
          return (
            <li key={group}>
              <Card title={`Groupe ${group}`} action={<span className="text-[14px] text-soft">{members.length} étudiants</span>} className="h-full">
                <div className="mb-4 flex h-3 overflow-hidden rounded-full" aria-hidden="true">{members.map((m) => <span key={m.userId} className="flex-1" style={{ background: `var(--thread-${m.clusterIndex % 8})` }} />)}</div>
                <ul className="flex flex-col gap-3">{members.map((m) => <li key={m.userId}><Person id={m.userId} color={m.clusterIndex} name={nameOf(m.userId)} detail={labelOf(m.clusterIndex)} /></li>)}</ul>
              </Card>
            </li>
          );
        })}
      </ul>
    </>
  );
}
