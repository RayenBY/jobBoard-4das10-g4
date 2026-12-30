"use server";

import { redirect } from "next/navigation";
import { api, load } from "@/lib/api";
import type { Course, Profile, Session, StudyGroup } from "@/lib/types";
import { type FormState, id, number, run, text } from "./run";

export async function saveCourse(_: FormState, data: FormData): Promise<FormState> {
  const existing = data.get("id");
  return run(async () => {
    const course = { title: text(data, "title"), description: text(data, "description"), subject: text(data, "subject"), level: text(data, "level") };
    if (!existing) return api("/api/courses", "POST", course);
    const current = await api<Course>(`/api/courses/${id(data)}`);
    return api(`/api/courses/${current.id}`, "PUT", { ...course, tutorId: current.tutorId });
  }, existing ? "Cours modifié." : "Cours créé.");
}

export async function deleteCourse(_: FormState, data: FormData): Promise<FormState> {
  const state = await run(() => api(`/api/courses/${id(data)}`, "DELETE"), "Cours supprimé.", {
    409: "Ce cours a déjà des inscrits ou des groupes : il ne peut plus être supprimé.",
  });
  if (state?.ok) redirect("/courses");
  return state;
}

/** Without a chosen student, the student who is logged in enrolls themselves. */
export async function enroll(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const studentId = data.has("studentId") ? id(data, "studentId") : (await api<Profile>("/api/profiles/me")).id;
    await api(`/api/courses/${id(data)}/enrollments`, "POST", { studentId });
  }, "Inscription enregistrée.", { 404: "Créez d'abord votre profil pour vous inscrire.", 409: "Cette personne est déjà inscrite à ce cours." });
}

export async function completeEnrollment(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/enrollments/${id(data)}/complete`, "POST"), "Cours validé. Les points arrivent dans quelques secondes.", {
    409: "Ce cours est déjà validé pour cet étudiant.",
  });
}

export async function generateGroups(_: FormState, data: FormData): Promise<FormState> {
  const weights = ["academicLevel", "skills", "learningStyle", "weeklyHours", "interests"]
    .map((name) => [name, number(data, name) ?? 0] as const)
    .filter(([, weight]) => weight > 0);
  const total = weights.reduce((sum, [, weight]) => sum + weight, 0);
  if (total === 0) return { ok: false, message: "Donnez de l'importance à au moins un critère." };
  const criteria = Object.fromEntries(weights.map(([name, weight]) => [name, weight / total])); // MS3 wants a total of 1

  let requestId = 0;
  const state = await run(async () => {
    const request = { groupCount: number(data, "groupCount"), criteria };
    requestId = (await api<{ requestId: number }>(`/api/courses/${id(data)}/group-generation-requests`, "POST", request)).requestId;
  }, "", {
    400: "Il faut au moins 3 étudiants inscrits, et pas plus de groupes que d'étudiants.",
  });
  if (state?.ok) redirect(`/courses/${id(data)}/generations/${requestId}`);
  return state;
}

export async function createGroups(_: FormState, data: FormData): Promise<FormState> {
  const state = await run(() => api(`/api/group-generation-requests/${id(data)}/groups`, "POST"), "Groupes créés.", {
    409: "Un de ces étudiants est déjà dans un groupe de ce cours.",
  });
  if (state?.ok) redirect(`/courses/${id(data, "courseId")}#groups`);
  return state;
}

/** Publishes the group (MS3 tells MS7 with RabbitMQ), then opens its team in the ranking (MS5). */
export async function publishGroup(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const group = await api<StudyGroup>(`/api/groups/${id(data)}`);
    await api(`/api/groups/${group.id}/publish`, "POST");
    if ((await load(`/api/gamification/teams/${group.id}`)).data === null) {
      await api("/api/gamification/teams", "POST", { groupId: group.id, name: `${group.name} · ${group.course.title}` }).catch(() => null);
    }
    // The message goes through RabbitMQ: wait a moment for the kickoff session, to show it at once
    for (let attempt = 0; attempt < 10; attempt++) {
      const sessions = await load<Session[]>(`/api/scheduling/sessions?groupId=${group.id}`);
      if (sessions.data?.some((session) => session.type === "KICKOFF")) return;
      await new Promise((resolve) => setTimeout(resolve, 500));
    }
  }, "Groupe publié. Sa séance de lancement est prête à être planifiée.", { 409: "Ce groupe n'a pas encore d'étudiant." });
}

export async function addMember(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/groups/${id(data)}/members`, "PUT", { add: [{ userId: id(data, "userId"), role: "MEMBER" }] }), "Étudiant ajouté au groupe.", {
    409: "Ce groupe est complet.",
  });
}

export async function removeMember(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api(`/api/groups/${id(data)}/members`, "PUT", { remove: [id(data, "userId")] }), "Étudiant retiré du groupe.");
}

export async function addDeadline(_: FormState, data: FormData): Promise<FormState> {
  return run(() => api("/api/scheduling/deadlines", "POST", {
    title: text(data, "title"), dueAt: text(data, "dueAt"), groupId: id(data, "groupId"), courseId: id(data, "courseId"),
  }), "Échéance ajoutée.");
}

export async function setDeadlineStatus(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const deadline = await api<object>(`/api/scheduling/deadlines/${id(data)}`);
    await api(`/api/scheduling/deadlines/${id(data)}`, "PUT", { ...deadline, status: text(data, "status") });
  }, "Échéance mise à jour.");
}
