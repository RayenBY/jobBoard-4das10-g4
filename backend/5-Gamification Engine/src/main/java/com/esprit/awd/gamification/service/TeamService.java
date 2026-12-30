package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.LevelProgress;
import com.esprit.awd.gamification.dto.TeamContributionEntry;
import com.esprit.awd.gamification.dto.TeamContributionsResponse;
import com.esprit.awd.gamification.dto.TeamLeaderboardEntry;
import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.dto.TeamResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.TeamBonusRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.NoSuchElementException;

@Service
public class TeamService {

    private final TeamRepository teamRepository;

    private final PointTransactionRepository transactionRepository;
    private final TeamBonusRepository teamBonusRepository;
    private final GamificationService gamificationService;

    public TeamService(TeamRepository teamRepository,
                       PointTransactionRepository transactionRepository,
                       TeamBonusRepository teamBonusRepository,
                       GamificationService gamificationService) {
        this.teamRepository = teamRepository;
        this.transactionRepository = transactionRepository;
        this.teamBonusRepository = teamBonusRepository;
        this.gamificationService = gamificationService;
    }

    @Transactional
    public Team createTeam(TeamRequest request) {
        if (request.groupId() == null || request.groupId() <= 0) {
            throw new InvalidRequestException("groupId obligatoire et strictement positif");
        }
        if (teamRepository.existsById(request.groupId())) {
            throw new IllegalStateException("L'equipe " + request.groupId() + " existe deja");
        }
        return teamRepository.save(new Team(request.groupId(), request.name().trim(), request.emblem()));
    }

    @Transactional
    public Team updateTeam(Long id, TeamRequest request) {
        Team team = getTeam(id);
        team.setName(request.name().trim());
        team.setEmblem(request.emblem());
        return teamRepository.save(team);
    }

    @Transactional(readOnly = true)
    public Team getTeam(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Equipe introuvable : " + id));
    }

    /** Equipe + total de points + niveau et jauge de progression. */
    @Transactional(readOnly = true)
    public TeamResponse getTeamDetails(Long id) {
        Team team = getTeam(id);
        long sum = transactionRepository.sumPointsByTeamId(id) + teamBonusRepository.sumPointsByTeamId(id);
        int total = (int) Math.max(0, Math.min(Integer.MAX_VALUE, sum));
        LevelProgress progress = gamificationService.computeProgress(total);
        return new TeamResponse(team.getId(), team.getName(), team.getEmblem(), total,
                progress.level(), progress.nextLevel(), progress.pointsToNextLevel(), progress.progressPercent());
    }

    /** Classement des equipes par total de points (egalite : plus petit id d'abord). Equipes a 0 point incluses. */
    @Transactional(readOnly = true)
    public List<TeamLeaderboardEntry> getLeaderboard(int limit) {
        if (limit < 1 || limit > GamificationService.MAX_PAGE_SIZE) {
            throw new InvalidRequestException("limit : doit etre compris entre 1 et " + GamificationService.MAX_PAGE_SIZE);
        }
        Map<Long, Long> sums = new HashMap<>();
        for (Object[] row : transactionRepository.sumPointsGroupedByTeam()) {
            sums.merge(((Number) row[0]).longValue(), ((Number) row[1]).longValue(), Long::sum);
        }
        for (Object[] row : teamBonusRepository.sumPointsGroupedByTeam()) {
            sums.merge(((Number) row[0]).longValue(), ((Number) row[1]).longValue(), Long::sum);
        }
        Map<Long, Integer> totals = new HashMap<>();
        sums.forEach((teamId, sum) -> totals.put(teamId, (int) Math.max(0, Math.min(Integer.MAX_VALUE, sum))));
        List<Team> ranked = teamRepository.findAll().stream()
                .sorted(Comparator.comparing((Team t) -> totals.getOrDefault(t.getId(), 0)).reversed()
                        .thenComparing(Team::getId))
                .limit(limit)
                .toList();
        return IntStream.range(0, ranked.size()).mapToObj(i -> {
            Team t = ranked.get(i);
            int total = totals.getOrDefault(t.getId(), 0);
            var level = gamificationService.computeProgress(total).level();
            return new TeamLeaderboardEntry(i + 1, t.getId(), t.getName(), t.getEmblem(), total,
                    level == null ? null : level.getName());
        }).toList();
    }

    /**
     * Repartition des contributions par membre : points nets de chaque etudiant dans l'equipe
     * (un net negatif compte pour 0) et part en % du total de l'equipe.
     */
    @Transactional(readOnly = true)
    public TeamContributionsResponse getContributions(Long teamId) {
        getTeam(teamId);
        List<long[]> rows = transactionRepository.sumPointsByStudentForTeam(teamId).stream()
                .map(r -> new long[] {((Number) r[0]).longValue(), Math.max(0L, ((Number) r[1]).longValue())})
                .sorted((a, b) -> a[1] != b[1] ? Long.compare(b[1], a[1]) : Long.compare(a[0], b[0]))
                .toList();
        long total = rows.stream().mapToLong(r -> r[1]).sum();
        List<TeamContributionEntry> members = rows.stream()
                .map(r -> new TeamContributionEntry(r[0], (int) r[1],
                        total == 0 ? 0 : (int) Math.round(r[1] * 100.0 / total)))
                .toList();
        return new TeamContributionsResponse(teamId, (int) Math.min(Integer.MAX_VALUE, total), members);
    }

    /**
     * Supprime une equipe. L'historique de points des etudiants est conserve ;
     * l'equipe disparait des classements.
     */
    @Transactional
    public void deleteTeam(Long id) {
        teamRepository.delete(getTeam(id));
    }

    @Transactional(readOnly = true)
    public List<Team> getTeams() {
        return teamRepository.findAll();
    }
}
