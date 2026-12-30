"use server";

import { api } from "@/lib/api";
import { type FormState, id, number, run, text } from "./run";

const USED = { 409: "Cet élément est utilisé ailleurs, ou ce nom existe déjà." };

export async function addSkillToCatalogue(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/skills", "POST", { name: text(data, "name"), category: text(data, "category") }), "Compétence ajoutée.", USED);
}
export async function deleteSkill(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/skills/${id(data)}`, "DELETE"), "Compétence supprimée.", USED);
}
export async function addRoom(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/scheduling/rooms", "POST", { name: text(data, "name"), capacity: number(data, "capacity"), building: text(data, "building") }), "Salle ajoutée.", USED);
}
export async function deleteRoom(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/scheduling/rooms/${id(data)}`, "DELETE"), "Salle supprimée.", USED);
}
export async function addBadge(_: FormState, data: FormData): Promise<FormState> {
  const condition = `POINTS>=${number(data, "points") ?? 0}`;
  return run(() => api("/api/gamification/badges", "POST", { name: text(data, "name"), description: text(data, "description"), condition }), "Badge ajouté.", USED);
}
export async function deleteBadge(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/gamification/badges/${id(data)}`, "DELETE"), "Badge supprimé.", USED);
}

export async function saveCard(_: FormState, data: FormData): Promise<FormState> {
  const card = {
    userId: String(id(data, "userId")), cardNumber: text(data, "cardNumber"), programId: id(data, "programId"),
    status: text(data, "status") ?? "ACTIVE", expiresAt: text(data, "expiresAt"),
  };
  return run(() => (data.get("id") ? api(`/api/cards/${id(data)}`, "PUT", card) : api("/api/cards", "POST", card)), "Carte enregistrée.", {
    409: "Cette personne a déjà une carte, ou ce numéro est déjà pris.",
  });
}
export async function deleteCard(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/cards/${id(data)}`, "DELETE"), "Carte supprimée.");
}
export async function addProgram(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/cards/programs", "POST", {
    name: text(data, "name"), type: text(data, "type"), className: text(data, "className"), backgroundColor: text(data, "backgroundColor"), foregroundColor: "#FFFFFF",
  }), "Programme ajouté.");
}
