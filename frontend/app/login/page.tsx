import type { Metadata } from "next";
import { ActionForm, Field, Submit } from "@/components/form";
import { Mark, Weave } from "@/components/weave";
import { login } from "@/lib/actions/auth";

export const metadata: Metadata = { title: "Connexion" };

export default async function LoginPage({ searchParams }: { searchParams: Promise<{ expired?: string }> }) {
  const { expired } = await searchParams;
  return (
    <div className="grid min-h-dvh lg:grid-cols-[1.1fr_1fr]">
      <div className="relative h-44 overflow-hidden bg-ink lg:h-auto">
        <Weave className="absolute inset-0 size-full" rows={18} columns={16} colors={["#60a5fa", "#f59e0b", "#93c5fd", "#2563eb", "#fcd34d", "#60a5fa"]} />
      </div>
      <main className="flex items-center justify-center px-5 py-10">
        <div className="w-full max-w-sm">
          <p className="mb-8 flex items-center gap-3 text-xl font-bold"><Mark size={36} />Skilloom</p>
          <h1 className="text-3xl font-bold">Apprendre se tisse à plusieurs</h1>
          <p className="mt-2 mb-8 text-soft">Connectez-vous pour retrouver vos cours, votre groupe et vos séances.</p>
          {expired && <p role="status" className="mb-5 rounded-control bg-amber-soft px-4 py-3 font-medium text-amber-dark">Votre session a expiré. Reconnectez-vous.</p>}
          <ActionForm action={login} className="flex flex-col gap-5">
            <Field label="Nom d'utilisateur" name="username" autoComplete="username" required autoFocus />
            <Field label="Mot de passe" name="password" type="password" autoComplete="current-password" required />
            <Submit>Se connecter</Submit>
          </ActionForm>
        </div>
      </main>
    </div>
  );
}
