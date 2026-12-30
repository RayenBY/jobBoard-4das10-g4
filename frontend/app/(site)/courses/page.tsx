import type { Metadata } from "next";
import { BookOpen, Plus, Search } from "lucide-react";
import { CourseFields } from "@/components/courses";
import { ActionForm, Modal, Submit } from "@/components/form";
import { buttonStyles, Card, Empty, PageHeader, RowLink, ServiceError, Tag } from "@/components/ui";
import { saveCourse } from "@/lib/actions/courses";
import { load } from "@/lib/api";
import { levelText } from "@/lib/labels";
import { getUser } from "@/lib/session";
import type { Course, Enrollment } from "@/lib/types";

export const metadata: Metadata = { title: "Cours et groupes" };

export default async function CoursesPage({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const { q = "" } = await searchParams;
  const { role } = await getUser();
  const courses = await load<Course[]>("/api/courses");
  const words = q.toLowerCase();
  const shown = (courses.data ?? []).filter((c) => `${c.title} ${c.subject ?? ""} ${c.level ?? ""}`.toLowerCase().includes(words));
  const enrollments = await Promise.all(shown.map((course) => load<Enrollment[]>(`/api/courses/${course.id}/enrollments`)));

  return (
    <>
      <PageHeader title="Cours et groupes" intro={role === "STUDENT" ? "Inscrivez-vous à un cours pour rejoindre un groupe." : "Ouvrez un cours pour gérer ses inscrits et former ses groupes."}>
        {role !== "STUDENT" && (
          <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Nouveau cours</>} title="Nouveau cours">
            <ActionForm action={saveCourse} className="flex flex-col gap-4"><CourseFields /><Submit>Créer le cours</Submit></ActionForm>
          </Modal>
        )}
      </PageHeader>
      <ServiceError of={courses} name="Cours" />
      <form role="search" className="mb-5 flex max-w-xl gap-2">
        <label htmlFor="q" className="sr-only">Rechercher un cours</label>
        <input id="q" name="q" type="search" defaultValue={q} placeholder="Titre, matière ou niveau" className="control" />
        <button className={buttonStyles.secondary}><Search className="size-5" aria-hidden="true" />Rechercher</button>
      </form>
      {shown.length > 0 ? (
        <Card>
          <ul className="divide-y divide-line">
            {shown.map((course, index) => {
              const list = enrollments[index].data;
              return (
                <li key={course.id} className="py-1">
                  <RowLink href={`/courses/${course.id}`}>
                    <span className="min-w-0 flex-1 basis-72">
                      <span className="block text-[17px] font-semibold">{course.title}</span>
                      <span className="block text-[14px] text-soft">{[course.subject, course.level && levelText(course.level)].filter(Boolean).join(" · ") || "Matière non précisée"}</span>
                    </span>
                    {role === "STUDENT" ? <MyStatus enrollment={list?.[0]} /> : list ? <Tag>{list.length} inscrit{list.length > 1 ? "s" : ""}</Tag> : <Tag>Autre tuteur</Tag>}
                  </RowLink>
                </li>
              );
            })}
          </ul>
        </Card>
      ) : (
        !courses.error && <Empty icon={BookOpen} title={q ? `Aucun cours ne correspond à « ${q} »` : "Aucun cours pour le moment"}>{q ? "Essayez un autre mot." : role === "STUDENT" ? "Les cours apparaîtront ici dès qu'un tuteur en crée un." : "Créez le premier cours avec le bouton Nouveau cours."}</Empty>
      )}
    </>
  );
}

function MyStatus({ enrollment }: { enrollment?: Enrollment }) {
  if (!enrollment) return <Tag>Non inscrit</Tag>;
  return enrollment.status === "COMPLETED" ? <Tag tone="success">Validé</Tag> : <Tag tone="info">Inscrit</Tag>;
}
