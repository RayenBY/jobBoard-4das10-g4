package tn.esprit.scheduling.event;

import java.util.List;

public record GroupPublishedEvent(Long groupId, Long courseId, String name,
                                  Long tutorId, List<Long> studentIds) {
}