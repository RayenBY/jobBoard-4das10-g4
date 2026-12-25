package com.esprit.awd.gamification;

import com.esprit.awd.gamification.model.ActionRecord;
import com.esprit.awd.gamification.model.ActionType;
import com.esprit.awd.gamification.repository.ActionRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("h2")
class ActionRecordTests {

    @Autowired
    private ActionRecordRepository repository;

    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    @Test
    void fiveActionTypesWithPositiveDefaultPoints() {
        assertEquals(5, ActionType.values().length);
        for (ActionType type : ActionType.values()) {
            assertTrue(type.getDefaultPoints() > 0);
        }
    }

    @Test
    void countsActionsPerStudentAndType() {
        repository.save(new ActionRecord(700L, ActionType.PEER_HELP, null, null));
        repository.save(new ActionRecord(700L, ActionType.PEER_HELP, 1L, null));
        repository.save(new ActionRecord(700L, ActionType.REGULARITY, null, null));
        repository.save(new ActionRecord(701L, ActionType.PEER_HELP, null, null));
        assertEquals(2, repository.countByStudentIdAndActionType(700L, ActionType.PEER_HELP));
        assertEquals(1, repository.countByStudentIdAndActionType(700L, ActionType.REGULARITY));
        assertEquals(0, repository.countByStudentIdAndActionType(700L, ActionType.PROFILE_COMPLETED));
        assertEquals(3, repository.findByStudentIdOrderByCreatedAtDesc(700L).size());
    }

    @Test
    void blankEventIdIsStoredAsNull() {
        ActionRecord a = repository.save(new ActionRecord(702L, ActionType.REGULARITY, null, "  "));
        repository.save(new ActionRecord(702L, ActionType.REGULARITY, null, ""));
        assertNull(a.getEventId());
        assertEquals(2, repository.countByStudentIdAndActionType(702L, ActionType.REGULARITY));
    }

    @Test
    void duplicateEventIdIsRejectedByDatabase() {
        repository.saveAndFlush(new ActionRecord(703L, ActionType.PEER_HELP, null, "act-1"));
        assertTrue(repository.existsByEventId("act-1"));
        assertFalse(repository.existsByEventId("act-2"));
        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(new ActionRecord(703L, ActionType.PEER_HELP, null, "act-1")));
    }
}
