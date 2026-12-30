"use client";

import { BookOpen, CalendarDays, HeartPulse, House, IdCard, LibraryBig, LogOut, Menu, MessageSquareText, Trophy, UserRound, UsersRound, X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useState } from "react";
import { logout } from "@/lib/actions/auth";
import { ROLES } from "@/lib/labels";
import type { Role } from "@/lib/types";
import { Mark } from "./weave";

const ALL: Role[] = ["STUDENT", "TUTOR", "ADMIN"];
const STAFF: Role[] = ["TUTOR", "ADMIN"];
const LINKS = [
  { href: "/", text: "Accueil", icon: House, roles: ALL },
  { href: "/courses", text: "Cours et groupes", icon: BookOpen, roles: ALL },
  { href: "/sessions", text: "Séances", icon: CalendarDays, roles: ALL },
  { href: "/surveys", text: "Sondages", icon: MessageSquareText, roles: ALL },
  { href: "/ranking", text: "Points et badges", icon: Trophy, roles: ALL },
  { href: "/profile", text: "Mon profil", icon: UserRound, roles: ["STUDENT"] },
  { href: "/card", text: "Ma carte", icon: IdCard, roles: ["STUDENT"] },
  { href: "/students", text: "Étudiants", icon: UsersRound, roles: STAFF },
  { href: "/follow-ups", text: "Suivi des groupes", icon: HeartPulse, roles: STAFF },
  { href: "/cards", text: "Cartes", icon: IdCard, roles: ["ADMIN"] },
  { href: "/catalogue", text: "Catalogue", icon: LibraryBig, roles: STAFF },
];

export function Navigation({ username, role }: { username: string; role: Role }) {
  const path = usePathname();
  const [open, setOpen] = useState(false);
  return (
    <aside className="sticky top-0 z-40 border-b border-line bg-surface lg:flex lg:h-dvh lg:w-64 lg:shrink-0 lg:flex-col lg:border-b-0 lg:border-r">
      <div className="flex items-center justify-between px-4 py-3 lg:px-6 lg:py-6">
        <Link href="/" className="flex min-h-11 items-center gap-3 text-xl font-bold"><Mark />Skilloom</Link>
        <button type="button" aria-expanded={open} aria-controls="menu" onClick={() => setOpen(!open)} className="flex min-h-11 items-center gap-2 rounded-control px-3 font-semibold hover:bg-sunken lg:hidden">
          {open ? <X className="size-5" aria-hidden="true" /> : <Menu className="size-5" aria-hidden="true" />}Menu
        </button>
      </div>
      <div id="menu" className={`${open ? "flex" : "hidden"} max-h-[calc(100dvh-68px)] flex-col overflow-y-auto border-t border-line px-3 py-3 lg:flex lg:max-h-none lg:flex-1 lg:border-t-0 lg:py-0`}>
        <nav aria-label="Navigation principale">
          <ul className="flex flex-col gap-1">
            {LINKS.filter((link) => link.roles.includes(role)).map(({ href, text, icon: Icon }) => {
              const current = href === "/" ? path === "/" : path === href || path.startsWith(href + "/");
              return (
                <li key={href}>
                  <Link href={href} onClick={() => setOpen(false)} aria-current={current ? "page" : undefined} className={`flex min-h-11 items-center gap-3 rounded-control px-3 text-[15px] font-semibold transition-colors duration-150 ${current ? "bg-primary text-white" : "text-soft hover:bg-primary-soft hover:text-primary-dark"}`}>
                    <Icon className="size-5" aria-hidden="true" />{text}
                  </Link>
                </li>
              );
            })}
          </ul>
        </nav>
        <form action={logout} className="mt-3 border-t border-line pt-3 lg:mt-auto lg:mb-4">
          <p className="px-3 pb-2"><span className="block font-semibold">{username}</span><span className="text-[14px] text-soft">{ROLES[role]}</span></p>
          <button className="flex min-h-11 w-full items-center gap-3 rounded-control px-3 text-[15px] font-semibold text-soft transition-colors duration-150 hover:bg-danger-soft hover:text-danger">
            <LogOut className="size-5" aria-hidden="true" />Se déconnecter
          </button>
        </form>
      </div>
    </aside>
  );
}
