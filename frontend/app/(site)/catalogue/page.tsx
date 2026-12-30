import type { Metadata } from "next";
import { Trash2 } from "lucide-react";
import { ActionForm, Confirm, Field, Submit } from "@/components/form";
import { Card, PageHeader, ServiceError } from "@/components/ui";
import { addBadge, addRoom, addSkillToCatalogue, deleteBadge, deleteRoom, deleteSkill } from "@/lib/actions/admin";
import { load } from "@/lib/api";
import { requireRole } from "@/lib/session";
import type { Badge, Room, Tag } from "@/lib/types";

export const metadata: Metadata = { title: "Catalogue" };

type Item = { id: number; name: string; detail?: string | null };

function Items({ items, remove }: { items: Item[]; remove?: typeof deleteSkill }) {
  if (items.length === 0) return <p className="mb-4 text-soft">Rien pour le moment.</p>;
  return (
    <ul className="mb-5 max-h-96 divide-y divide-line overflow-y-auto">
      {items.map((item) => (
        <li key={item.id} className="flex min-h-13 items-center justify-between gap-3 py-1">
          <span><span className="block font-semibold">{item.name}</span>{item.detail && <span className="block text-[14px] text-soft">{item.detail}</span>}</span>
          {remove && <Confirm action={remove} id={item.id} label={`Supprimer ${item.name}`} button={<Trash2 className="size-4" aria-hidden="true" />} title={`Supprimer ${item.name} ?`} text="Cette action est définitive." confirm="Supprimer" />}
        </li>
      ))}
    </ul>
  );
}

export default async function CataloguePage() {
  const admin = (await requireRole("TUTOR", "ADMIN")).role === "ADMIN";
  const [skills, rooms, badges] = await Promise.all([load<Tag[]>("/api/skills"), load<Room[]>("/api/scheduling/rooms"), load<Badge[]>("/api/gamification/badges")]);
  return (
    <>
      <PageHeader title="Catalogue" intro={admin ? "Les listes utilisées dans toute la plateforme." : "Vous pouvez ajouter des compétences. Les salles et les badges sont gérés par l'administration."} />
      <div className="grid items-start gap-5 lg:grid-cols-2 xl:grid-cols-3">
        <Card title="Compétences">
          <ServiceError of={skills} name="Compétences" />
          <Items items={(skills.data ?? []).map((s) => ({ ...s, detail: s.category }))} remove={deleteSkill} />
          <ActionForm action={addSkillToCatalogue} className="flex flex-col gap-4 border-t border-line pt-5"><Field label="Compétence" name="name" required maxLength={100} /><Field label="Catégorie" name="category" maxLength={100} /><div><Submit look="secondary">Ajouter</Submit></div></ActionForm>
        </Card>
        <Card title="Salles">
          <ServiceError of={rooms} name="Salles" />
          <Items items={(rooms.data ?? []).map((r) => ({ ...r, detail: `${r.capacity} places${r.building ? `, ${r.building}` : ""}` }))} remove={admin ? deleteRoom : undefined} />
          {admin && <ActionForm action={addRoom} className="flex flex-col gap-4 border-t border-line pt-5"><Field label="Salle" name="name" required maxLength={100} /><Field label="Places" name="capacity" type="number" min={1} required /><Field label="Bâtiment" name="building" maxLength={100} /><div><Submit look="secondary">Ajouter</Submit></div></ActionForm>}
        </Card>
        <Card title="Badges">
          <ServiceError of={badges} name="Badges" />
          <Items items={(badges.data ?? []).map((b) => ({ ...b, detail: b.description }))} remove={admin ? deleteBadge : undefined} />
          {admin && <ActionForm action={addBadge} className="flex flex-col gap-4 border-t border-line pt-5"><Field label="Badge" name="name" required maxLength={100} /><Field label="Description" name="description" maxLength={255} /><Field label="Points nécessaires" name="points" type="number" min={0} required /><div><Submit look="secondary">Ajouter</Submit></div></ActionForm>}
        </Card>
      </div>
    </>
  );
}
