"use server";

import { redirect } from "next/navigation";
import { api } from "@/lib/api";
import type { Participant, Session } from "@/lib/types";
import { type FormState, id, number, run, text } from "./run";

const REFUSED = {
  400: "Vérifiez la date : la fin doit être après le début.",
  409: "Cette salle est déjà réservée à cette heure, ou trop petite pour le groupe.",
};

function schedule(data: FormData) {
  const date = text(data, "date");
  const at = (name: string) => (date && text(data, name) ? `${date}T${text(data, name)}:00` : null);
  const roomId = number(data, "roomId");
  return { startAt: at("start"), endAt: at("end"), room: roomId ? { id: roomId } : null, meetingLink: text(data, "meetingLink"), description: text(data, "description") };
}

/** A new session for a published group: the kickoff session gives the course and the students. */
export async function createSession(_: FormState, data: FormData): Promise<FormState> {
  let sessionId = 0;
  const state = await run(async () => {
    const kickoff = await api<Session>(`/api/scheduling/sessions/${id(data, "kickoffId")}`);
    const members = await api<Participant[]>(`/api/scheduling/sessions/${kickoff.id}/participants`);
    const participantIds = members.map((member) => member.userId);
    const session = {
      ...schedule(data), title: text(data, "title"), type: text(data, "type"),
      groupId: kickoff.groupId, courseId: kickoff.courseId, organizerId: participantIds[0], participantIds,
    };
    sessionId = (await api<Session>("/api/scheduling/sessions", "POST", session)).id;
  }, "", REFUSED);
  if (state?.ok) redirect(`/sessions/${sessionId}`);
  return state;
}

export async function planSession(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const session = await api<Session>(`/api/scheduling/sessions/${id(data)}`);
    await api(`/api/scheduling/sessions/${session.id}`, "PUT", { ...session, ...schedule(data), title: text(data, "title") });
  }, "Séance enregistrée.", REFUSED);
}

export async function closeSession(_: FormState, data: FormData): Promise<FormState> {
  const done = data.get("status") === "DONE";
  return run(async () => {
    const session = await api<Session>(`/api/scheduling/sessions/${id(data)}`);
    await api(`/api/scheduling/sessions/${session.id}`, "PUT", { ...session, status: done ? "DONE" : "CANCELLED" });
  }, done ? "Séance terminée. Le sondage du groupe est ouvert." : "Séance annulée.", { 409: "Cette séance est déjà terminée ou annulée." });
}

export async function answerInvitation(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/scheduling/participants/${id(data)}`, "PUT", { response: text(data, "response") }), "Réponse enregistrée.");
}

export async function recordAttendance(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/scheduling/participants/${id(data)}`, "PUT", { attended: data.get("attended") === "true" }), "Présence enregistrée.");
}

export async function addAvailability(_: FormState, data: FormData): Promise<FormState> {
  const startTime = text(data, "startTime");
  const endTime = text(data, "endTime");
  if (startTime && endTime && startTime >= endTime) return { ok: false, message: "La fin doit être après le début." };
  return run(async () => {
    const { id: userId } = await api<{ id: number }>("/api/profiles/me");
    await api("/api/scheduling/availabilities", "POST", { userId, dayOfWeek: text(data, "dayOfWeek"), startTime, endTime });
  }, "Disponibilité ajoutée.");
}

export async function removeAvailability(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/scheduling/availabilities/${id(data)}`, "DELETE"), "Disponibilité retirée.");
}
