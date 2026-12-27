package studentcardservice.event;

// The message User Profiling publishes. The names must match its JSON
public record ProfileUpdatedEvent(String eventId, Long profileId,
                                  String firstName, String lastName, String avatarUrl) {
}
