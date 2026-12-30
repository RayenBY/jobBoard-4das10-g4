package com.awd.feedback.service;

import com.awd.feedback.client.GamificationClient;
import com.awd.feedback.dto.GroupFollowUpRequest;
import com.awd.feedback.dto.TeamDto;
import com.awd.feedback.model.GroupFollowUp;
import com.awd.feedback.model.GroupHealth;
import com.awd.feedback.repository.GroupFollowUpRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GroupFollowUpService {

    private final GroupFollowUpRepository repository;
    private final GamificationClient gamificationClient;

    public GroupFollowUpService(GroupFollowUpRepository repository, GamificationClient gamificationClient) {
        this.repository = repository;
        this.gamificationClient = gamificationClient;
    }

    public List<GroupFollowUp> findAll() {
        return repository.findAll();
    }

    public GroupFollowUp findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Suivi introuvable : " + id));
    }

    public GroupFollowUp create(GroupFollowUpRequest request) {
        if (request.groupId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "groupId est obligatoire");
        }
        if (repository.findByGroupName(request.groupName()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un suivi existe deja pour le groupe : " + request.groupName());
        }
        // Appel synchrone vers MS5 : 404 si l'equipe n'existe pas, 503 si MS5 est arrete
        TeamDto team = gamificationClient.findTeam(request.groupId());

        GroupFollowUp followUp = new GroupFollowUp(request.groupName(), healthOrDefault(request.health()));
        followUp.setGroupId(request.groupId());
        followUp.setTeamPoints(team.totalPoints());
        followUp.setTeacherNote(request.teacherNote());
        return repository.save(followUp);
    }

    // Le nom du groupe ne change pas : il identifie le suivi
    public GroupFollowUp update(Long id, GroupFollowUpRequest request) {
        GroupFollowUp followUp = findById(id);
        followUp.setHealth(healthOrDefault(request.health()));
        followUp.setTeacherNote(request.teacherNote());
        return repository.save(followUp);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }

    private GroupHealth healthOrDefault(GroupHealth health) {
        return health == null ? GroupHealth.SAIN : health;
    }
}