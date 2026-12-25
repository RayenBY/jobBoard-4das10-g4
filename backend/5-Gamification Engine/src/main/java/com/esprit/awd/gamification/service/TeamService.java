package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.LevelProgress;
import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.dto.TeamResponse;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class TeamService {

    private final TeamRepository teamRepository;

    private final PointTransactionRepository transactionRepository;
    private final GamificationService gamificationService;

    public TeamService(TeamRepository teamRepository,
                       PointTransactionRepository transactionRepository,
                       GamificationService gamificationService) {
        this.teamRepository = teamRepository;
        this.transactionRepository = transactionRepository;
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
        int total = (int) Math.max(0, Math.min(Integer.MAX_VALUE, transactionRepository.sumPointsByTeamId(id)));
        LevelProgress progress = gamificationService.computeProgress(total);
        return new TeamResponse(team.getId(), team.getName(), team.getEmblem(), total,
                progress.level(), progress.nextLevel(), progress.pointsToNextLevel(), progress.progressPercent());
    }

    @Transactional(readOnly = true)
    public List<Team> getTeams() {
        return teamRepository.findAll();
    }
}
