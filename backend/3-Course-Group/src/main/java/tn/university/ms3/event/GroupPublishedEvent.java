package tn.university.ms3.event;

import java.util.List;

/** Sent to MS7, which creates the kickoff session of the group. */
public record GroupPublishedEvent(
        String eventId,
        Long groupId,
        Long courseId,
        String name,
        Long tutorId,
        List<Long> studentIds) {
}
