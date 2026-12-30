import Link from "next/link";
import { buttonStyles } from "@/components/ui";

export default function NotFound() {
  return (
    <div className="max-w-lg">
      <h1 className="text-3xl font-bold">Page introuvable</h1>
      <p className="mt-2 mb-6 text-soft">Cet élément n&apos;existe pas, ou il a été supprimé.</p>
      <Link href="/" className={buttonStyles.primary}>Revenir à l&apos;accueil</Link>
    </div>
  );
}
