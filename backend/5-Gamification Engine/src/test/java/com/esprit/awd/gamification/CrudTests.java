package com.esprit.awd.gamification;

import com.esprit.awd.gamification.dto.AddPointsRequest;
import com.esprit.awd.gamification.dto.AvatarRequest;
import com.esprit.awd.gamification.dto.CreateBadgeRequest;
import com.esprit.awd.gamification.dto.TeamRequest;
import com.esprit.awd.gamification.exception.InvalidRequestException;
import com.esprit.awd.gamification.model.Avatar;
import com.esprit.awd.gamification.model.Badge;
import com.esprit.awd.gamification.repository.AvatarRepository;
import com.esprit.awd.gamification.repository.BadgeRepository;
import com.esprit.awd.gamification.repository.PointTransactionRepository;
import com.esprit.awd.gamification.repository.StudentBadgeRepository;
import com.esprit.awd.gamification.repository.StudentGamificationRepository;
import com.esprit.awd.gamification.repository.TeamRepository;
import com.esprit.awd.gamification.service.AvatarService;
import com.esprit.awd.gamification.service.GamificationService;
import com.esprit.awd.gamification.service.TeamService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lot 6A : CRUD complet des badges, des avatars et suppression d'equipe. */
@SpringBootTest
@ActiveProfiles("h2")
class CrudTests {

    @Autowired
    private GamificationService service;
    @Autowired
    private AvatarService avatarService;
    @Autowired
    private TeamService teamService;
    @Autowired
    private BadgeRepository badgeRepository;
    @Autowired
    private AvatarRepository avatarRepository;
    @Autowired
    private StudentBadgeRepository studentBadgeRepository;
    @Autowired
    private StudentGamificationRepository studentRepository;
    @Autowired
    private PointTransactionRepository transactionRepository;
    @Autowired
    private TeamRepository teamRepository;

    @BeforeEach
    @AfterEach
    void clean() {
        studentBadgeRepository.deleteAll();
        transactionRepository.deleteAll();
        studentRepository.deleteAll();
        teamRepository.deleteAll();
        badgeRepository.findAll().stream()
                .filter(b -> b.getName().startsWith("T6A"))
                .forEach(badgeRepository::delete);
        avatarRepository.findAll().stream()
                .filter(a -> a.getName().startsWith("T6A"))
                .forEach(avatarRepository::delete);
    }

    // ------------------------------------------------------------ badges

    @Test
    void getBadgeReturnsItAndUnknownIsNotFound() {
        Badge created = service.createBadge(new CreateBadgeRequest("T6A get", "d", "POINTS>=9000"));
        assertEquals("T6A get", service.getBadge(created.getId()).getName());
        assertThrows(NoSuchElementException.class, () -> service.getBadge(999_999L));
    }

    @Test
    void updateBadgeChangesAllFieldsAndTrimsName() {
        Badge created = service.createBadge(new CreateBadgeRequest("T6A old", "old", "POINTS>=9000"));
        Badge updated = service.updateBadge(created.getId(),
                new CreateBadgeRequest("  T6A new ", "new", "POINTS>=9100"));
        assertEquals("T6A new", updated.getName());
        assertEquals("new", updated.getDescription());
        assertEquals("POINTS>=9100", updated.getCondition());
        assertEquals("T6A new", badgeRepository.findById(created.getId()).orElseThrow().getName());
    }

    @Test
    void updateBadgeKeepingItsOwnNameIsAllowed() {
        Badge created = service.createBadge(new CreateBadgeRequest("T6A same", "d", "POINTS>=9000"));
        Badge updated = service.updateBadge(created.getId(),
                new CreateBadgeRequest("T6A same", "autre description", "POINTS>=9000"));
        assertEquals("autre description", updated.getDescription());
    }

    @Test
    void updateBadgeToAnotherBadgeNameIsRefused() {
        service.createBadge(new CreateBadgeRequest("T6A first", "d", "POINTS>=9000"));
        Badge second = service.createBadge(new CreateBadgeRequest("T6A second", "d", "POINTS>=9000"));
        assertThrows(IllegalStateException.class, () -> service.updateBadge(second.getId(),
                new CreateBadgeRequest("t6a FIRST", "d", "POINTS>=9000")));
    }

    @Test
    void updateBadgeWithInvalidConditionIsRefused() {
        Badge created = service.createBadge(new CreateBadgeRequest("T6A bad", "d", "POINTS>=9000"));
        assertThrows(InvalidRequestException.class, () -> service.updateBadge(created.getId(),
                new CreateBadgeRequest("T6A bad", "d", "N'IMPORTE QUOI")));
    }

    @Test
    void updateUnknownBadgeIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> service.updateBadge(999_999L,
                new CreateBadgeRequest("T6A x", "d", "POINTS>=1")));
    }

    @Test
    void updateBadgeAwardsStudentsWhoNowQualify() {
        service.addPoints(new AddPointsRequest(6001L, 40, "TEST", null));
        Badge created = service.createBadge(new CreateBadgeRequest("T6A late", "d", "POINTS>=9000"));
        assertFalse(service.getBadges(6001L).stream().anyMatch(b -> "T6A late".equals(b.name())));

        service.updateBadge(created.getId(), new CreateBadgeRequest("T6A late", "d", "POINTS>=40"));
        assertTrue(service.getBadges(6001L).stream().anyMatch(b -> "T6A late".equals(b.name())));
    }

    @Test
    void deleteBadgeRemovesItFromStudents() {
        Badge created = service.createBadge(new CreateBadgeRequest("T6A gone", "d", "POINTS>=10"));
        service.addPoints(new AddPointsRequest(6002L, 20, "TEST", null));
        assertTrue(service.getBadges(6002L).stream().anyMatch(b -> "T6A gone".equals(b.name())));

        service.deleteBadge(created.getId());

        assertFalse(badgeRepository.existsById(created.getId()));
        assertFalse(studentBadgeRepository.findByStudentId(6002L).stream()
                .anyMatch(sb -> sb.getBadgeId().equals(created.getId())));
        assertFalse(service.getBadges(6002L).stream().anyMatch(b -> "T6A gone".equals(b.name())));
    }

    @Test
    void deleteUnknownBadgeIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> service.deleteBadge(999_999L));
    }

    // ------------------------------------------------------------ avatars

    @Test
    void createAndGetAvatar() {
        Avatar created = avatarService.createAvatar(new AvatarRequest("  T6A Star ", "/avatars/star.png", 150));
        assertEquals("T6A Star", created.getName());
        Avatar found = avatarService.getAvatar(created.getId());
        assertEquals("/avatars/star.png", found.getImageUrl());
        assertEquals(150, found.getRequiredPoints());
    }

    @Test
    void duplicateAvatarNameIsRefused() {
        avatarService.createAvatar(new AvatarRequest("T6A Dup", null, 0));
        assertThrows(IllegalStateException.class,
                () -> avatarService.createAvatar(new AvatarRequest("t6a dup", null, 10)));
    }

    @Test
    void updateAvatarChangesFieldsAndAllowsOwnName() {
        Avatar created = avatarService.createAvatar(new AvatarRequest("T6A Old", "a.png", 10));
        Avatar updated = avatarService.updateAvatar(created.getId(), new AvatarRequest("T6A Old", "b.png", 20));
        assertEquals("b.png", updated.getImageUrl());
        assertEquals(20, updated.getRequiredPoints());
    }

    @Test
    void updateAvatarToAnotherAvatarNameIsRefused() {
        avatarService.createAvatar(new AvatarRequest("T6A One", null, 0));
        Avatar two = avatarService.createAvatar(new AvatarRequest("T6A Two", null, 0));
        assertThrows(IllegalStateException.class,
                () -> avatarService.updateAvatar(two.getId(), new AvatarRequest("T6A One", null, 0)));
    }

    @Test
    void unknownAvatarIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> avatarService.getAvatar(999_999L));
        assertThrows(NoSuchElementException.class,
                () -> avatarService.updateAvatar(999_999L, new AvatarRequest("T6A x", null, 0)));
        assertThrows(NoSuchElementException.class, () -> avatarService.deleteAvatar(999_999L));
    }

    @Test
    void deleteUnusedAvatarWorks() {
        Avatar created = avatarService.createAvatar(new AvatarRequest("T6A Free", null, 0));
        avatarService.deleteAvatar(created.getId());
        assertFalse(avatarRepository.existsById(created.getId()));
    }

    @Test
    void deleteAvatarUsedByAStudentIsRefused() {
        Avatar created = avatarService.createAvatar(new AvatarRequest("T6A Used", null, 10));
        service.addPoints(new AddPointsRequest(6003L, 20, "TEST", null));
        service.selectAvatar(6003L, created.getId());

        assertThrows(IllegalStateException.class, () -> avatarService.deleteAvatar(created.getId()));
        assertTrue(avatarRepository.existsById(created.getId()));
    }

    // ------------------------------------------------------------ equipes

    @Test
    void deleteTeamRemovesItButKeepsPointHistory() {
        teamService.createTeam(new TeamRequest(61L, "A supprimer", null));
        service.addPoints(new AddPointsRequest(6004L, 30, "TEST", null, 61L));

        teamService.deleteTeam(61L);

        assertThrows(NoSuchElementException.class, () -> teamService.getTeam(61L));
        assertTrue(teamService.getLeaderboard(10).stream().noneMatch(e -> e.teamId() == 61L));
        assertEquals(1, transactionRepository.findAll().size());
        assertEquals(30, studentRepository.findByStudentId(6004L).orElseThrow().getTotalPoints());
    }

    @Test
    void deleteUnknownTeamIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> teamService.deleteTeam(999_999L));
    }
}
