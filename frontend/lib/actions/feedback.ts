"use server";

import { cookies } from "next/headers";
import { redirect } from "next/navigation";
import { api } from "@/lib/api";
import { getUser } from "@/lib/session";
import type { Survey } from "@/lib/types";
import { type FormState, id, number, run, text } from "./run";

/** Answers are anonymous, so the service cannot know who answered: this browser remembers it. */
export async function answerSurvey(_: FormState, data: FormData): Promise<FormState> {
  const state = await run(
    () => api(`/api/feedback/surveys/${id(data)}/responses`, "POST", { score: number(data, "score") ?? 0, comment: text(data, "comment") }),
    "Merci, votre réponse anonyme est envoyée.",
    { 400: "Choisissez une note de 1 à 5.", 409: "Ce sondage est fermé." },
  );
  if (state?.ok) {
    const { username } = await getUser();
    const jar = await cookies();
    const name = `skilloom_answered_${username}`;
    jar.set(name, [jar.get(name)?.value, id(data)].filter(Boolean).join("."), { httpOnly: true, sameSite: "lax", path: "/", maxAge: 60 * 60 * 24 * 180 });
  }
  return state;
}

export async function closeSurvey(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const survey = await api<Survey>(`/api/feedback/surveys/${id(data)}`);
    await api(`/api/feedback/surveys/${survey.id}`, "PUT", { ...survey, active: false });
  }, "Sondage fermé. Le résultat est envoyé au classement des équipes.");
}

export async function deleteResponse(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/feedback/surveys/${id(data, "surveyId")}/responses/${id(data)}`, "DELETE"), "Réponse supprimée.");
}

const ROLE_REFUSED = "Votre rôle ne permet pas cette action. Connectez-vous avec un compte tuteur ou administrateur.";

/** MS6 reads the points of the team in MS5: 404 if there is no such team, 503 if MS5 does not answer. */
export async function createFollowUp(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/feedback/groups", "POST", {
    groupName: text(data, "groupName"), groupId: id(data, "groupId"), health: text(data, "health"), teacherNote: text(data, "teacherNote"),
  }), "Suivi créé.", {
    400: "Indiquez le nom du groupe et l'identifiant de l'équipe (un nombre).",
    403: ROLE_REFUSED,
    404: "Aucune équipe ne correspond à cet identifiant.",
    409: "Ce groupe existe déjà dans le suivi. Choisissez un autre nom.",
    503: "Le service des équipes ne répond pas. Réessayez plus tard.",
  });
}

/** Only the health and the note change: the name identifies the follow-up. */
export async function updateFollowUp(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/feedback/groups/${id(data)}`, "PUT", {
    groupName: text(data, "groupName"), health: text(data, "health"), teacherNote: text(data, "teacherNote"),
  }), "Suivi enregistré.", { 403: ROLE_REFUSED, 404: "Ce suivi n'existe plus." });
}

export async function deleteFollowUp(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/feedback/groups/${id(data)}`, "DELETE"), "Suivi supprimé.", { 403: ROLE_REFUSED, 404: "Ce suivi n'existe plus." });
}

export async function chooseAvatar(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const { id: studentId } = await api<{ id: number }>("/api/profiles/me");
    await api(`/api/gamification/students/${studentId}/avatar`, "PUT", { avatarId: id(data) });
  }, "Avatar choisi.", { 404: "Gagnez vos premiers points pour choisir un avatar.", 409: "Il vous manque des points pour cet avatar." });
}

export async function rewardStudent(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/gamification/actions", "POST", { studentId: id(data), actionType: text(data, "actionType") }), "Points attribués.");
}

/** The number of a card is given by the administration: this browser remembers it. */
export async function openCard(_: FormState, data: FormData): Promise<FormState> {
  const state = await run(() => api(`/api/cards/${id(data)}`), "Carte trouvée.", {
    403: "Cette carte n'est pas la vôtre. Vérifiez le numéro donné par l'administration.",
    404: "Aucune carte ne porte ce numéro.",
  });
  if (!state?.ok) return state;
  const { username } = await getUser();
  (await cookies()).set(`skilloom_card_${username}`, String(id(data)), { httpOnly: true, sameSite: "lax", path: "/", maxAge: 60 * 60 * 24 * 365 });
  redirect("/card");
}
