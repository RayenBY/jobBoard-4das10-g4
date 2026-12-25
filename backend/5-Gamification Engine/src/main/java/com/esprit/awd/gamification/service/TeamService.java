package com.esprit.awd.gamification.service;

import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.TeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class TeamService {

    private final TeamRepository teamRepository;

    public TeamService(TeamRepository teamRepository) {
        this.teamRepository = teamRepository;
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

    @Transactional(readOnly = true)
    public List<Team> getTeams() {
        return teamRepository.findAll();
    }
}
