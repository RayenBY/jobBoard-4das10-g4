package tn.esprit.jobboard.userservice.client;

import java.util.List;

/** The part of the answer of Gamification that MS2 uses. The names must match its JSON. */
public record GamificationStudent(int totalPoints, Level level, List<Badge> badges) {

    public record Level(String name) {
    }

    public record Badge(String name) {
    }
}
