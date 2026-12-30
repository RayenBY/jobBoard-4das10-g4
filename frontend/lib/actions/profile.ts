"use server";

import { api } from "@/lib/api";
import type { Profile } from "@/lib/types";
import { type FormState, id, number, run, text } from "./run";

export async function saveProfile(_: FormState, data: FormData): Promise<FormState> {
  const profile = {
    firstName: text(data, "firstName"), lastName: text(data, "lastName"), email: text(data, "email"), phone: text(data, "phone"),
    bio: text(data, "bio"), avatarUrl: text(data, "avatarUrl"), academicLevel: text(data, "academicLevel"),
    learningStyle: text(data, "learningStyle"), weeklyHours: number(data, "weeklyHours"),
  };
  const existing = data.get("id");
  return run(
    () => (existing ? api(`/api/profiles/${id(data)}`, "PUT", profile) : api("/api/profiles", "POST", profile)),
    existing ? "Profil enregistré." : "Profil créé. Vous pouvez vous inscrire aux cours.",
    { 409: "Votre compte a déjà un profil. Rechargez la page." },
  );
}

const sentSkills = (profile: Profile) => profile.skills.map(({ skillId, level, yearsOfPractice }) => ({ skillId, level, yearsOfPractice }));

export async function addSkill(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const skillId = id(data, "skillId");
    const profile = await api<Profile>("/api/profiles/me");
    const others = sentSkills(profile).filter((skill) => skill.skillId !== skillId);
    const skill = { skillId, level: number(data, "level"), yearsOfPractice: number(data, "yearsOfPractice") ?? 0 };
    await api(`/api/profiles/${profile.id}/skills`, "PUT", { skills: [...others, skill] });
  }, "Compétence enregistrée.");
}

export async function removeSkill(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const skillId = id(data);
    const profile = await api<Profile>("/api/profiles/me");
    await api(`/api/profiles/${profile.id}/skills`, "PUT", { skills: sentSkills(profile).filter((skill) => skill.skillId !== skillId) });
  }, "Compétence retirée.");
}

export async function saveInterests(_: FormState, data: FormData): Promise<FormState> {
  return run(async () => {
    const profile = await api<Profile>("/api/profiles/me");
    await api(`/api/profiles/${profile.id}/interests`, "PUT", { interestIds: data.getAll("interest").map(Number) });
  }, "Centres d'intérêt enregistrés.");
}
