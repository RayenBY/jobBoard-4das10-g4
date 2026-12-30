"use client";

import { buttonStyles } from "@/components/ui";

export default function ErrorPage({ reset }: { error: Error; reset: () => void }) {
  return (
    <div className="max-w-lg">
      <h1 className="text-3xl font-bold">Cette page n&apos;a pas pu s&apos;afficher</h1>
      <p className="mt-2 mb-6 text-soft">Un des services ne répond peut-être pas encore. Réessayez dans quelques secondes.</p>
      <button type="button" onClick={reset} className={buttonStyles.primary}>Réessayer</button>
    </div>
  );
}
