package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Team;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("h2")
class TeamServiceTests {

    @Autowired
    private TeamService teamService;

    @Autowired
    private TeamRepository teamRepository;

    @BeforeEach
    void clean() {
        teamRepository.deleteAll();
    }

    @Test
    void createAndGetTeam() {
        Team created = teamService.createTeam(new TeamRequest(4L, "  Les Aigles ", "eagle.png"));
        assertEquals(4L, created.getId());
        Team found = teamService.getTeam(4L);
        assertEquals("Les Aigles", found.getName());
        assertEquals("eagle.png", found.getEmblem());
    }

    @Test
    void duplicateTeamIsRefused() {
        teamService.createTeam(new TeamRequest(5L, "A", null));
        assertThrows(IllegalStateException.class,
                () -> teamService.createTeam(new TeamRequest(5L, "B", null)));
    }

    @Test
    void missingGroupIdIsRefused() {
        assertThrows(InvalidRequestException.class,
                () -> teamService.createTeam(new TeamRequest(null, "A", null)));
        assertThrows(InvalidRequestException.class,
                () -> teamService.createTeam(new TeamRequest(0L, "A", null)));
    }

    @Test
    void updateChangesNameAndEmblem() {
        teamService.createTeam(new TeamRequest(6L, "Old", "old.png"));
        Team updated = teamService.updateTeam(6L, new TeamRequest(null, "New", "new.png"));
        assertEquals("New", updated.getName());
        assertEquals("new.png", teamService.getTeam(6L).getEmblem());
    }

    @Test
    void unknownTeamIs404() {
        assertThrows(NoSuchElementException.class, () -> teamService.getTeam(999L));
        assertThrows(NoSuchElementException.class,
                () -> teamService.updateTeam(999L, new TeamRequest(null, "X", null)));
    }

    @Test
    void listReturnsAllTeams() {
        teamService.createTeam(new TeamRequest(7L, "A", null));
        teamService.createTeam(new TeamRequest(8L, "B", null));
        assertEquals(2, teamService.getTeams().size());
    }
}
