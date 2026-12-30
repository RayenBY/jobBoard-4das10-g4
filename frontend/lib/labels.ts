import type { CardStatus, Day, Deadline, GroupHealth, LearningStyle, Participant, Role, SessionStatus, SessionType } from "./types.ts";

export type Tone = "neutral" | "info" | "success" | "warning" | "danger";
type Label = { text: string; tone: Tone };

export const ROLES: Record<Role, string> = { STUDENT: "Étudiant", TUTOR: "Tuteur", ADMIN: "Administrateur" };
export const LEARNING_STYLES: Record<LearningStyle, string> = {
  VISUAL: "Visuel (schémas, vidéos)",
  AUDITORY: "Auditif (écoute, discussion)",
  READING_WRITING: "Lecture et écriture",
  KINESTHETIC: "Pratique (en faisant)",
};
/** Written without accents in the profiles: it is the format that MS4 reads. */
export const ACADEMIC_LEVELS = ["1ere annee", "2eme annee", "3eme annee", "4eme annee", "5eme annee"];
export const levelText = (level: string) => level.replace(/^1ere annee$/, "1re année").replace(/^([2-5])eme annee$/, "$1e année");

/** "Level 4 - READING_WRITING - Java" (written by MS4) becomes "4e année, lecture et écriture, Java". The level is an average. */
export const clusterText = (label: string) =>
  label
    .split(" - ")
    .map((part) => {
      const level = /^Level ([\d.]+)$/.exec(part)?.[1];
      if (level) return level.includes(".") ? `niveau moyen ${level.replace(".", ",")}` : level === "1" ? "1re année" : `${level}e année`;
      return part in LEARNING_STYLES ? LEARNING_STYLES[part as LearningStyle].replace(/ \(.*/, "").toLowerCase() : part;
    })
    .join(", ");
export const SESSION_TYPES: Record<SessionType, string> = {
  KICKOFF: "Lancement", WORK_SESSION: "Séance de travail", REVIEW: "Revue", DEFENSE: "Soutenance",
};
export const SESSION_STATUS: Record<SessionStatus, Label> = {
  TO_SCHEDULE: { text: "À planifier", tone: "warning" },
  PLANNED: { text: "Planifiée", tone: "info" },
  DONE: { text: "Terminée", tone: "success" },
  CANCELLED: { text: "Annulée", tone: "danger" },
};
export const RESPONSES: Record<Participant["response"], Label> = {
  PENDING: { text: "Sans réponse", tone: "neutral" },
  ACCEPTED: { text: "Présence confirmée", tone: "success" },
  DECLINED: { text: "Absent", tone: "danger" },
};
export const DEADLINES: Record<Deadline["status"], Label> = {
  OPEN: { text: "En cours", tone: "info" },
  MET: { text: "Rendu", tone: "success" },
  MISSED: { text: "Manqué", tone: "danger" },
};
export const HEALTH: Record<GroupHealth, Label> = {
  SAIN: { text: "Tout va bien", tone: "success" },
  A_SURVEILLER: { text: "À surveiller", tone: "warning" },
  EN_DIFFICULTE: { text: "En difficulté", tone: "danger" },
};
export const CARD_STATUS: Record<CardStatus, Label> = {
  ACTIVE: { text: "Active", tone: "success" },
  SUSPENDED: { text: "Suspendue", tone: "warning" },
  EXPIRED: { text: "Expirée", tone: "danger" },
};
export const DAYS: Record<Day, string> = {
  MONDAY: "Lundi", TUESDAY: "Mardi", WEDNESDAY: "Mercredi", THURSDAY: "Jeudi", FRIDAY: "Vendredi", SATURDAY: "Samedi", SUNDAY: "Dimanche",
};
export const ACTIONS = {
  ON_TIME_DELIVERABLE: "Livrable rendu à temps (50 pts)",
  FIRST_CONTRIBUTION: "Première contribution (30 pts)",
  PROFILE_COMPLETED: "Profil complété (20 pts)",
  PEER_HELP: "Aide à un camarade (15 pts)",
  REGULARITY: "Régularité (10 pts)",
};
/** Why points were given: MS5 stores a code for the automatic ones, and free text for the others. */
export function reasonText(reason: string | null) {
  if (reason === "COURSE_COMPLETED") return "Cours validé";
  return reason && reason in ACTIONS ? ACTIONS[reason as keyof typeof ACTIONS].replace(/ \(.*/, "") : (reason ?? "Points");
}
