import "server-only";
import { cookies } from "next/headers";
import { cache } from "react";
import { load, type Loaded } from "./api";
import { getUser } from "./session";
import type { Participant, Profile, Session } from "./types";

export const myProfile = cache((): Promise<Loaded<Profile>> => load<Profile>("/api/profiles/me"));

/** Names to show next to the numbers used by the other services. Only the staff may read the whole list. */
export async function namesOf(ids: Iterable<number>): Promise<(id: number) => string> {
  const wanted = [...new Set(ids)];
  const { role } = await getUser();
  let profiles: (Profile | null)[] = [];
  if (wanted.length > 0) {
    profiles = role === "STUDENT"
      ? await Promise.all(wanted.map(async (id) => (await load<Profile>(`/api/profiles/${id}`)).data))
      : ((await load<Profile[]>(`/api/profiles?ids=${wanted.join(",")}`)).data ?? []);
  }
  const names = new Map(profiles.filter((profile) => profile !== null).map((p) => [p.id, `${p.firstName} ${p.lastName}`]));
  return (id) => names.get(id) ?? `Étudiant ${id}`;
}

export type SessionWithPeople = Session & { participants: Participant[] };

/** The sessions the user may follow: all of them for the staff, only their own for a student. */
export const visibleSessions = cache(async (): Promise<Loaded<SessionWithPeople[]>> => {
  const sessions = await load<Session[]>("/api/scheduling/sessions");
  if (!sessions.data) return { data: null, error: sessions.error };
  const all = await Promise.all(sessions.data.map(async (session) => ({
    ...session,
    participants: (await load<Participant[]>(`/api/scheduling/sessions/${session.id}/participants`)).data ?? [],
  })));
  const { role } = await getUser();
  if (role !== "STUDENT") return { data: all, error: null };
  const me = (await myProfile()).data?.id;
  return { data: all.filter((session) => session.participants.some((p) => p.userId === me)), error: null };
});

/** Surveys created by MS6 are named "Group 12": the number is the group. */
export const groupOfSurvey = (groupName: string | null) => Number(/^Group (\d+)$/.exec(groupName ?? "")?.[1] ?? 0) || null;

/** The surveys answered from this browser (the service keeps the answers anonymous). */
export async function answeredSurveys(): Promise<Set<number>> {
  const { username } = await getUser();
  const value = (await cookies()).get(`skilloom_answered_${username}`)?.value ?? "";
  return new Set(value.split(".").map(Number));
}
