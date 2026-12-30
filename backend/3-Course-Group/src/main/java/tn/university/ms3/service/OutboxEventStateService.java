package tn.university.ms3.service;

import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.university.ms3.entity.OutboxEvent;
import tn.university.ms3.entity.OutboxEventStatus;
import tn.university.ms3.repository.OutboxEventRepository;

@Service
public class OutboxEventStateService {

    private final OutboxEventRepository outboxEventRepository;

    public OutboxEventStateService(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public void markPublished(Long id) {
        OutboxEvent event = outboxEventRepository.findById(id).orElseThrow();
        event.setStatus(OutboxEventStatus.PUBLISHED);
        event.setPublishedAt(LocalDateTime.now());
        event.setLastError(null);
    }

    @Transactional
    public void scheduleRetry(OutboxEvent event, String error, LocalDateTime nextAttemptAt) {
        OutboxEvent current = outboxEventRepository.findById(event.getId()).orElseThrow();
        current.setAttemptCount(current.getAttemptCount() + 1);
        current.setNextAttemptAt(nextAttemptAt);
        current.setLastError(error.length() <= 2000 ? error : error.substring(0, 2000));
    }
}
