import { Toasts } from "@/components/form";
import { Navigation } from "@/components/nav";
import { getUser } from "@/lib/session";

export default async function SiteLayout({ children }: { children: React.ReactNode }) {
  const user = await getUser();
  return (
    <Toasts>
      <a href="#content" className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-control focus:bg-ink focus:px-4 focus:py-3 focus:text-white">Aller au contenu</a>
      <div className="lg:flex">
        <Navigation username={user.username} role={user.role} />
        <main id="content" tabIndex={-1} className="mx-auto w-full min-w-0 max-w-6xl px-4 py-8 outline-none sm:px-8 lg:py-12">{children}</main>
      </div>
    </Toasts>
  );
}
