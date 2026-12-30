import type { Metadata } from "next";
import { Search, UsersRound } from "lucide-react";
import { buttonStyles, Card, Empty, PageHeader, Person, RowLink, ServiceError } from "@/components/ui";
import { load } from "@/lib/api";
import { levelText } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { Profile } from "@/lib/types";

export const metadata: Metadata = { title: "Étudiants" };

export default async function StudentsPage({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  await requireRole("TUTOR", "ADMIN");
  const { q = "" } = await searchParams;
  const students = await load<Profile[]>("/api/profiles");
  const shown = (students.data ?? [])
    .filter((p) => `${p.firstName} ${p.lastName} ${p.academicLevel ?? ""} ${p.skills.map((s) => s.name).join(" ")}`.toLowerCase().includes(q.toLowerCase()))
    .sort((a, b) => a.lastName.localeCompare(b.lastName));
  return (
    <>
      <PageHeader title="Étudiants" intro="Les étudiants qui ont créé leur profil." />
      <ServiceError of={students} name="Profils" />
      <form role="search" className="mb-5 flex max-w-xl gap-2">
        <label htmlFor="q" className="sr-only">Rechercher un étudiant</label>
        <input id="q" name="q" type="search" defaultValue={q} placeholder="Nom, niveau ou compétence" className="control" />
        <button className={buttonStyles.secondary}><Search className="size-5" aria-hidden="true" />Rechercher</button>
      </form>
      {shown.length > 0 ? (
        <Card>
          <ul className="divide-y divide-line">
            {shown.map((p) => <li key={p.id} className="py-1"><RowLink href={`/students/${p.id}`}><Person id={p.id} name={`${p.firstName} ${p.lastName}`} detail={p.academicLevel ? levelText(p.academicLevel) : "Niveau non précisé"} /><span className="text-[14px] text-soft">{p.skills.map((s) => s.name).join(", ") || "Aucune compétence"}</span></RowLink></li>)}
          </ul>
        </Card>
      ) : !students.error && <Empty icon={UsersRound} title={q ? `Aucun étudiant ne correspond à « ${q} »` : "Aucun profil"}>{q ? "Essayez un autre mot." : "Chaque étudiant crée son profil à sa première connexion."}</Empty>}
    </>
  );
}
