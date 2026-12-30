import type { Metadata } from "next";
import { WalletCards } from "lucide-react";
import { cookies } from "next/headers";
import { ActionForm, Field, Submit } from "@/components/form";
import { StudentCardView } from "@/components/student-card";
import { buttonStyles, Card, PageHeader, ServiceError } from "@/components/ui";
import { openCard } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { requireRole } from "@/lib/session";
import type { CardProgram, StudentCard } from "@/lib/types";

export const metadata: Metadata = { title: "Ma carte" };

export default async function CardPage({ searchParams }: { searchParams: Promise<{ wallet?: string }> }) {
  const { username } = await requireRole("STUDENT");
  const { wallet } = await searchParams;
  const id = Number((await cookies()).get(`skilloom_card_${username}`)?.value);
  const [card, programs] = await Promise.all([Number.isSafeInteger(id) && id > 0 ? load<StudentCard>(`/api/cards/${id}`) : { data: null, error: null }, load<CardProgram[]>("/api/cards/programs")]);
  return (
    <>
      <PageHeader title="Ma carte" intro="Votre carte d'étudiant numérique." />
      <ServiceError of={card} name="Carte" />
      {wallet && <p role="alert" className="mb-5 max-w-xl rounded-control bg-amber-soft p-4 text-amber-dark">Le fichier Apple Wallet n&apos;est pas disponible : les certificats Apple ne sont pas installés sur le serveur.</p>}
      {card.data && (
        <div className="mb-8 max-w-md">
          <StudentCardView card={card.data} color={programs.data?.find((p) => p.name === card.data!.programName)?.backgroundColor} />
          <a href={`/card/wallet/${encodeURIComponent(card.data.walletPath.split("/").pop()!)}`} className={`${buttonStyles.primary} mt-4`}><WalletCards className="size-5" aria-hidden="true" />Ajouter à Apple Wallet</a>
        </div>
      )}
      <Card title={card.data ? "Ouvrir une autre carte" : "Ouvrir ma carte"} className="max-w-md">
        <ActionForm action={openCard} className="flex flex-col gap-4">
          <Field label="Identifiant de la carte" name="id" type="number" min={1} required hint="L'administration vous le donne à la création de la carte." />
          <div><Submit look={card.data ? "secondary" : "primary"}>Afficher la carte</Submit></div>
        </ActionForm>
      </Card>
    </>
  );
}
