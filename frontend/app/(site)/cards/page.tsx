import type { Metadata } from "next";
import { IdCard, Pencil, Plus, Trash2 } from "lucide-react";
import { ActionForm, Confirm, Field, Modal, Select, Submit } from "@/components/form";
import { Card, Empty, PageHeader, Person, ServiceError, Tag } from "@/components/ui";
import { addProgram, deleteCard, saveCard } from "@/lib/actions/admin";
import { load } from "@/lib/api";
import { shortDate } from "@/lib/dates";
import { CARD_STATUS } from "@/lib/labels";
import { requireRole } from "@/lib/session";
import type { CardProgram, Profile, StudentCard } from "@/lib/types";

export const metadata: Metadata = { title: "Cartes" };

const statuses = Object.entries(CARD_STATUS).map(([value, { text }]) => ({ value, text }));

export default async function CardsPage() {
  await requireRole("ADMIN");
  const [cards, programs, students] = await Promise.all([load<StudentCard[]>("/api/cards"), load<CardProgram[]>("/api/cards/programs"), load<Profile[]>("/api/profiles")]);
  const list = cards.data ?? [];
  const kinds = programs.data ?? [];
  const without = (students.data ?? []).filter((p) => !list.some((c) => c.userId === String(p.id)));
  const programOptions = kinds.map((p) => ({ value: p.id, text: [p.name, p.className].filter(Boolean).join(" · ") }));
  return (
    <>
      <PageHeader title="Cartes" intro="Donnez à l'étudiant l'identifiant de sa carte : il l'ouvre depuis son compte.">
        {kinds.length > 0 && without.length > 0 && (
          <Modal look="primary" button={<><Plus className="size-5" aria-hidden="true" />Nouvelle carte</>} title="Nouvelle carte">
            <ActionForm action={saveCard} className="flex flex-col gap-4">
              <Select label="Étudiant" name="userId" required placeholder="Choisir" options={without.map((p) => ({ value: p.id, text: `${p.firstName} ${p.lastName}` }))} />
              <Field label="Numéro de carte" name="cardNumber" required maxLength={50} />
              <Select label="Programme" name="programId" required options={programOptions} />
              <Field label="Valable jusqu'au" name="expiresAt" type="date" />
              <Submit>Créer la carte</Submit>
            </ActionForm>
          </Modal>
        )}
      </PageHeader>
      <ServiceError of={cards} name="Cartes" /><ServiceError of={programs} name="Programmes" /><ServiceError of={students} name="Profils" />
      <div className="grid items-start gap-5 xl:grid-cols-[2fr_1fr]">
        <Card title={`Cartes (${list.length})`}>
          {list.length > 0 ? (
            <ul className="divide-y divide-line">
              {list.map((card) => (
                <li key={card.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                  <Person id={Number(card.userId) || card.id} name={card.fullName} detail={`Identifiant ${card.id} · N° ${card.cardNumber}${card.expiresAt ? ` · jusqu'au ${shortDate(card.expiresAt)}` : ""}`} />
                  <span className="flex items-center">
                    <Tag tone={CARD_STATUS[card.status].tone}>{CARD_STATUS[card.status].text}</Tag>
                    <Modal look="ghost" button={<Pencil className="size-4" aria-hidden="true" />} label={`Modifier la carte de ${card.fullName}`} title={`Carte de ${card.fullName}`}>
                      <ActionForm action={saveCard} className="flex flex-col gap-4" keep>
                        <input type="hidden" name="id" value={card.id} /><input type="hidden" name="userId" value={card.userId} />
                        <Field label="Numéro de carte" name="cardNumber" required maxLength={50} defaultValue={card.cardNumber} />
                        <Select label="Programme" name="programId" required defaultValue={kinds.find((p) => p.name === card.programName && p.className === card.className)?.id} options={programOptions} />
                        <Select label="Statut" name="status" required defaultValue={card.status} options={statuses} />
                        <Field label="Valable jusqu'au" name="expiresAt" type="date" defaultValue={card.expiresAt?.slice(0, 10) ?? ""} />
                        <Submit>Enregistrer</Submit>
                      </ActionForm>
                    </Modal>
                    <Confirm action={deleteCard} id={card.id} label={`Supprimer la carte de ${card.fullName}`} button={<Trash2 className="size-4" aria-hidden="true" />} title="Supprimer cette carte ?" text={`La carte de ${card.fullName} sera supprimée définitivement. Pour la bloquer un moment, passez plutôt son statut à Suspendue.`} confirm="Supprimer la carte" />
                  </span>
                </li>
              ))}
            </ul>
          ) : <Empty icon={IdCard} title="Aucune carte">{kinds.length === 0 ? "Créez d'abord un programme." : without.length === 0 ? "Aucun étudiant n'a encore créé son profil." : "Créez la première avec le bouton Nouvelle carte."}</Empty>}
        </Card>
        <Card title="Programmes">
          {kinds.length > 0 && <ul className="mb-5 flex flex-col gap-3 border-b border-line pb-5">{kinds.map((p) => <li key={p.id} className="flex items-center gap-3"><span className="size-5 shrink-0 rounded border border-line" style={{ background: p.backgroundColor ?? "#2563eb" }} aria-hidden="true" /><span>{p.name}{p.className && ` · ${p.className}`}</span></li>)}</ul>}
          <ActionForm action={addProgram} className="flex flex-col gap-4">
            <Field label="Nom du programme" name="name" required maxLength={100} />
            <Field label="Classe" name="className" maxLength={50} />
            <Select label="Pour" name="type" required options={[{ value: "STUDENT", text: "Étudiants" }, { value: "TEACHER", text: "Enseignants" }]} />
            <Field label="Couleur" name="backgroundColor" type="color" defaultValue="#2563eb" />
            <div><Submit look="secondary">Ajouter le programme</Submit></div>
          </ActionForm>
        </Card>
      </div>
    </>
  );
}
