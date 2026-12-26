package studentcardservice.client;

// What User Profiling answers for one user. The names must match its JSON
public record UserProfile(String firstName, String lastName, String avatarUrl) {
}
