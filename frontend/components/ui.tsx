import { CircleAlert, type LucideIcon } from "lucide-react";
import Link from "next/link";
import type { Tone } from "@/lib/labels";
import type { Loaded } from "@/lib/api";

const BUTTON = "inline-flex min-h-11 items-center justify-center gap-2 rounded-control px-4 text-[15px] font-semibold transition-colors duration-150 disabled:opacity-50";
export const buttonStyles = {
  primary: `${BUTTON} bg-primary text-white hover:bg-primary-dark active:bg-ink`,
  secondary: `${BUTTON} border border-line-strong bg-surface text-ink hover:border-primary hover:text-primary-dark active:bg-primary-soft`,
  ghost: `${BUTTON} px-3 text-primary-dark hover:bg-primary-soft active:bg-line`,
  danger: `${BUTTON} bg-danger text-white hover:bg-ink`,
};
export type ButtonStyle = keyof typeof buttonStyles;

export function PageHeader({ title, intro, children }: { title: string; intro?: React.ReactNode; children?: React.ReactNode }) {
  return (
    <header className="mb-8 flex flex-wrap items-end justify-between gap-4">
      <div className="max-w-2xl">
        <h1 className="text-3xl font-bold">{title}</h1>
        {intro && <p className="mt-2 text-soft">{intro}</p>}
      </div>
      {children && <div className="flex flex-wrap gap-2">{children}</div>}
    </header>
  );
}

export function Card({ title, action, children, id, className = "" }: {
  title?: React.ReactNode; action?: React.ReactNode; children: React.ReactNode; id?: string; className?: string;
}) {
  return (
    <section id={id} className={`scroll-mt-24 rounded-card border border-line bg-surface p-5 sm:p-6 ${className}`}>
      {(title || action) && (
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          {title && <h2 className="text-lg font-bold">{title}</h2>}
          {action}
        </div>
      )}
      {children}
    </section>
  );
}

const TONES: Record<Tone, string> = {
  neutral: "bg-sunken text-soft",
  info: "bg-primary-soft text-primary-dark",
  success: "bg-success-soft text-success",
  warning: "bg-amber-soft text-amber-dark",
  danger: "bg-danger-soft text-danger",
};
export function Tag({ tone = "neutral", children }: { tone?: Tone; children: React.ReactNode }) {
  return <span className={`inline-flex items-center gap-1 whitespace-nowrap rounded-md px-2 py-0.5 text-[13px] font-semibold ${TONES[tone]}`}>{children}</span>;
}

export function Empty({ icon: Icon, title, children }: { icon: LucideIcon; title: string; children?: React.ReactNode }) {
  return (
    <div className="flex flex-col items-start gap-2 rounded-control bg-sunken p-5">
      <Icon className="size-6 text-primary" aria-hidden="true" />
      <p className="font-semibold">{title}</p>
      {children && <div className="max-w-prose text-[15px] text-soft">{children}</div>}
    </div>
  );
}

/** Says which data is missing when a microservice is stopped. */
export function ServiceError({ of, name }: { of: Loaded<unknown>; name: string }) {
  if (!of.error) return null;
  return (
    <p role="alert" className="mb-4 flex items-start gap-2 rounded-control bg-danger-soft p-4 text-[15px] text-danger">
      <CircleAlert className="mt-0.5 size-5 shrink-0" aria-hidden="true" />
      <span><strong>{name} :</strong> {of.error}</span>
    </p>
  );
}

export function Person({ id, name, detail, color }: { id: number; name: string; detail?: React.ReactNode; color?: number }) {
  const initials = name.split(" ").map((word) => word[0]).slice(0, 2).join("").toUpperCase();
  return (
    <span className="flex min-w-0 items-center gap-3">
      <span aria-hidden="true" className="grid size-9 shrink-0 place-items-center rounded-lg text-[13px] font-bold text-white" style={{ background: `var(--thread-${(color ?? id) % 8})` }}>
        {initials}
      </span>
      <span className="min-w-0">
        <span className="block truncate font-semibold" title={name}>{name}</span>
        {detail && <span className="block text-[14px] text-soft">{detail}</span>}
      </span>
    </span>
  );
}

export function Meter({ percent, label }: { percent: number; label: string }) {
  return (
    <div role="progressbar" aria-label={label} aria-valuenow={percent} aria-valuemin={0} aria-valuemax={100} className="h-3 overflow-hidden rounded-full bg-sunken">
      <div className="h-full rounded-full bg-amber" style={{ width: `${percent}%` }} />
    </div>
  );
}

export function RowLink({ href, children }: { href: string; children: React.ReactNode }) {
  return (
    <Link href={href} className="-mx-3 flex min-h-14 flex-wrap items-center justify-between gap-x-4 gap-y-1 rounded-control px-3 py-2.5 transition-colors duration-150 hover:bg-primary-soft">
      {children}
    </Link>
  );
}
