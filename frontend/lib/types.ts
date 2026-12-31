export type Role = "STUDENT" | "TUTOR" | "ADMIN";

// MS1 - Student Cards
export type CardStatus = "ACTIVE" | "SUSPENDED" | "EXPIRED";
export type StudentCard = {
  id: number; userId: string; cardNumber: string; fullName: string; photoUrl: string | null;
  status: CardStatus; expiresAt: string | null; programName: string; programType: "STUDENT" | "TEACHER";
  className: string | null; walletPath: string;
};
export type CardProgram = {
  id: number; name: string; type: "STUDENT" | "TEACHER"; className: string | null;
  backgroundColor: string | null; foregroundColor: string | null;
};

// MS2 - User / Profiling
export type LearningStyle = "VISUAL" | "AUDITORY" | "READING_WRITING" | "KINESTHETIC";
export type Tag = { id: number; name: string; category: string | null };
export type ProfileSkill = { skillId: number; name: string; category: string | null; level: number; yearsOfPractice: number };
export type Profile = {
  id: number; accountId: string; firstName: string; lastName: string; email: string; phone: string | null;
  bio: string | null; avatarUrl: string | null; academicLevel: string | null; learningStyle: LearningStyle | null;
  weeklyHours: number | null; skills: ProfileSkill[]; interests: Tag[];
};

// MS3 - Course Group
export type Course = {
  id: number; title: string; description: string | null; subject: string | null; level: string | null; tutorId: number | null;
};
export type Enrollment = {
  id: number; courseId: number; studentId: number; status: "ACTIVE" | "COMPLETED" | "DROPPED"; completedAt: string | null;
};
export type StudyGroup = { id: number; name: string; capacity: number | null; course: Course };
export type GroupMember = { id: number; userId: number; role: "OWNER" | "MEMBER" };
export type GenerationStatus = {
  requestId: number; courseId: number; runId: string; status: "PENDING" | "RUNNING" | "DONE" | "FAILED";
  groupCount: number; silhouetteScore: number | null; errorMessage: string | null;
};
export type Assignment = { userId: number; clusterIndex: number; groupIndex: number };

// MS4 - ML Clustering
export type Cluster = { clusterIndex: number; label: string; size: number };

// MS5 - Gamification
export type Level = { id: number; name: string; requiredPoints: number };
export type Badge = { id: number; name: string; description: string | null; condition: string };
export type GameProfile = { studentId: number; totalPoints: number; level: Level | null; badges: Badge[]; selectedAvatarId: number | null };
/** MS2: the profile with what MS2 reads in Gamification. level is null before the first points. */
export type Progress = { profileId: number; firstName: string; lastName: string; totalPoints: number; level: string | null; badges: string[] };
export type LevelProgress = {
  totalPoints: number; level: Level | null; nextLevel: Level | null; pointsToNextLevel: number | null; progressPercent: number;
};
export type LeaderboardEntry = { studentId: number; totalPoints: number; currentLevelId: number | null };
export type Avatar = { id: number; name: string; requiredPoints: number };
export type PointTransaction = { id: number; points: number; reason: string | null; createdAt: string };
export type TeamEntry = { rank: number; teamId: number; name: string; totalPoints: number; levelName: string | null };

// MS6 - Group Feedback
export type Survey = { id: number; title: string; groupName: string | null; active: boolean; createdAt: string };
export type SurveyStats = { surveyId: number; responseCount: number; averageScore: number };
export type SurveyResponse = { id: number; score: number; comment: string | null };
export type GroupHealth = "SAIN" | "A_SURVEILLER" | "EN_DIFFICULTE";
export type FollowUp = { id: number; groupName: string; groupId: number; teamPoints: number; health: GroupHealth; teacherNote: string | null };

// MS7 - Scheduling
export type SessionType = "KICKOFF" | "WORK_SESSION" | "REVIEW" | "DEFENSE";
export type SessionStatus = "TO_SCHEDULE" | "PLANNED" | "DONE" | "CANCELLED";
export type Room = { id: number; name: string; capacity: number; building: string | null };
export type Session = {
  id: number; title: string; description: string | null; startAt: string | null; endAt: string | null;
  meetingLink: string | null; type: SessionType; status: SessionStatus; groupId: number; courseId: number;
  organizerId: number; room: Room | null;
};
export type Participant = {
  id: number; sessionId: number; userId: number; response: "PENDING" | "ACCEPTED" | "DECLINED"; attended: boolean;
};
export type Day = "MONDAY" | "TUESDAY" | "WEDNESDAY" | "THURSDAY" | "FRIDAY" | "SATURDAY" | "SUNDAY";
export type Availability = { id: number; userId: number; dayOfWeek: Day; startTime: string; endTime: string };
export type Deadline = { id: number; title: string; dueAt: string; groupId: number; courseId: number; status: "OPEN" | "MET" | "MISSED" };
