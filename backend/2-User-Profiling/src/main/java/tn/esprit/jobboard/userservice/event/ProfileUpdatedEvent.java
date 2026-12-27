package tn.esprit.jobboard.userservice.event;

/**
 * The message published in RabbitMQ when a profile is updated.
 * Student Cards reads this JSON: the names must stay the same on both sides.
 */
public record ProfileUpdatedEvent(String eventId, Long profileId,
                                  String firstName, String lastName, String avatarUrl) {
}
