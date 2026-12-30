import type { Metadata } from "next";
import { Award, Check, Lock, Trophy, UsersRound } from "lucide-react";
import { ActionForm, Submit } from "@/components/form";
import { Card, Empty, Meter, PageHeader, Person, ServiceError, Tag } from "@/components/ui";
import { chooseAvatar } from "@/lib/actions/feedback";
import { load } from "@/lib/api";
import { myProfile, namesOf } from "@/lib/data";
import { shortDate } from "@/lib/dates";
import { reasonText } from "@/lib/labels";
import { getUser } from "@/lib/session";
import type { Avatar, Badge, GameProfile, LeaderboardEntry, Level, LevelProgress, PointTransaction, TeamEntry } from "@/lib/types";

export const metadata: Metadata = { title: "Points et badges" };

export default async function RankingPage() {
  const { role } = await getUser();
  const me = role === "STUDENT" ? (await myProfile()).data?.id : undefined;
  const [board, teams, levels, badges, mine] = await Promise.all([
    load<LeaderboardEntry[]>("/api/gamification/leaderboard?limit=10"),
    load<TeamEntry[]>("/api/gamification/teams/leaderboard"),
    load<Level[]>("/api/gamification/levels"),
    load<Badge[]>("/api/gamification/badges"),
    me ? load<GameProfile>(`/api/gamification/students/${me}`) : null,
  ]);
  const entries = board.data ?? [];
  const nameOf = await namesOf(entries.map((e) => e.studentId));
  const levelOf = (id: number | null) => levels.data?.find((l) => l.id === id)?.name ?? "Beginner";
  const owned = new Set(mine?.data?.badges.map((b) => b.id));

  return (
    <>
      <PageHeader title="Points et badges" intro="Les points viennent des cours validés, des séances suivies et des livrables rendus à temps." />
      <ServiceError of={board} name="Gamification" />
      {me && <MyProgress id={me} game={mine?.data ?? null} />}
      <div className="grid items-start gap-5 lg:grid-cols-2">
        <Card title="Classement des étudiants">
          {entries.length > 0 ? (
            <ol className="divide-y divide-line">
              {entries.map((entry, index) => (
                <li key={entry.studentId} className={`flex min-h-16 items-center gap-3 py-2 ${entry.studentId === me ? "-mx-3 rounded-control bg-primary-soft px-3" : ""}`}>
                  <span className="w-6 text-center text-lg font-bold tabular-nums text-soft">{index + 1}</span>
                  <span className="min-w-0 flex-1"><Person id={entry.studentId} name={nameOf(entry.studentId)} detail={entry.studentId === me ? `C'est vous · ${levelOf(entry.currentLevelId)}` : levelOf(entry.currentLevelId)} /></span>
                  <span className="font-bold tabular-nums">{entry.totalPoints} pts</span>
                </li>
              ))}
            </ol>
          ) : <Empty icon={Trophy} title="Le classement est vide">Les premiers points arrivent quand un cours est validé.</Empty>}
        </Card>
        <Card title="Classement des équipes">
          <ServiceError of={teams} name="Équipes" />
          {teams.data?.length ? (
            <ol className="divide-y divide-line">
              {teams.data.map((team) => (
                <li key={team.teamId} className="flex min-h-16 items-center gap-3 py-2">
                  <span className="w-6 text-center text-lg font-bold tabular-nums text-soft">{team.rank}</span>
                  <span className="min-w-0 flex-1"><span className="block font-semibold">{team.name}</span>{team.levelName && <span className="text-[14px] text-soft">{team.levelName}</span>}</span>
                  <span className="font-bold tabular-nums">{team.totalPoints} pts</span>
                </li>
              ))}
            </ol>
          ) : <Empty icon={UsersRound} title="Aucune équipe">Chaque groupe publié devient une équipe.</Empty>}
        </Card>
        <Card title="Badges à gagner" className="lg:col-span-2">
          <ServiceError of={badges} name="Badges" />
          <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {(badges.data ?? []).map((badge) => (
              <li key={badge.id} className="flex items-start gap-3">
                <span className={`grid size-11 shrink-0 place-items-center rounded-control ${owned.has(badge.id) ? "bg-amber text-ink" : "bg-sunken text-soft"}`}><Award className="size-6" aria-hidden="true" /></span>
                <span><span className="flex flex-wrap items-center gap-2 font-semibold">{badge.name}{owned.has(badge.id) && <Tag tone="success">Obtenu</Tag>}</span><span className="block text-[14px] text-soft">{badge.description}</span></span>
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </>
  );
}

async function MyProgress({ id, game }: { id: number; game: GameProfile | null }) {
  const [level, avatars, history] = await Promise.all([
    load<LevelProgress>(`/api/gamification/students/${id}/level`),
    load<Avatar[]>("/api/gamification/avatars"),
    load<{ content: PointTransaction[] }>(`/api/gamification/students/${id}/transactions?page=0&size=6`),
  ]);
  const points = game?.totalPoints ?? 0;
  const progress = level.data;
  return (
    <div className="mb-5 grid items-start gap-5 lg:grid-cols-2">
      <Card title="Ma progression">
        <p className="text-4xl font-bold tabular-nums">{points} <span className="text-base font-semibold text-soft">points</span></p>
        <p className="mt-1 mb-4 font-semibold text-amber-dark">{progress?.level?.name ?? "Beginner"}</p>
        <Meter percent={progress?.progressPercent ?? 0} label="Progression vers le niveau suivant" />
        <p className="mt-2 text-[14px] text-soft">{progress?.nextLevel ? `Encore ${progress.pointsToNextLevel} points avant ${progress.nextLevel.name}.` : progress ? "Vous avez atteint le dernier niveau." : "Terminez un cours pour gagner vos premiers points."}</p>
        {history.data && history.data.content.length > 0 && (
          <div className="mt-5 border-t border-line pt-4">
            <h3 className="mb-1 font-semibold">Derniers points</h3>
            <ul>{history.data.content.map((t) => <li key={t.id} className="flex justify-between gap-3 py-1.5"><span className="min-w-0">{reasonText(t.reason)} <span className="text-[14px] text-soft">{shortDate(t.createdAt)}</span></span><span className="font-bold tabular-nums">{t.points > 0 && "+"}{t.points}</span></li>)}</ul>
          </div>
        )}
      </Card>
      <Card title="Mon avatar">
        <ServiceError of={avatars} name="Avatars" />
        <ul className="grid gap-2">
          {(avatars.data ?? []).map((avatar) => {
            const chosen = game?.selectedAvatarId === avatar.id;
            const locked = points < avatar.requiredPoints;
            return (
              <li key={avatar.id} className="flex min-h-14 items-center justify-between gap-3">
                <Person id={avatar.id} name={avatar.name} detail={avatar.requiredPoints ? `Dès ${avatar.requiredPoints} points` : "Pour tous"} />
                {chosen ? <Tag tone="success"><Check className="size-3.5" aria-hidden="true" />Choisi</Tag> : locked ? <Tag><Lock className="size-3.5" aria-hidden="true" />{avatar.requiredPoints - points} pts manquants</Tag> : (
                  <ActionForm action={chooseAvatar}><input type="hidden" name="id" value={avatar.id} /><Submit look="secondary" label={`Choisir ${avatar.name}`}>Choisir</Submit></ActionForm>
                )}
              </li>
            );
          })}
        </ul>
      </Card>
    </div>
  );
}
