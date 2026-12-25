package com.esprit.awd.gamification.model;

/** Actions pouvant donner lieu a des points et a des badges, avec leurs points par defaut. */
public enum ActionType {

    PROFILE_COMPLETED(20),
    FIRST_CONTRIBUTION(30),
    ON_TIME_DELIVERABLE(50),
    PEER_HELP(15),
    REGULARITY(10);

    private final int defaultPoints;

    ActionType(int defaultPoints) {
        this.defaultPoints = defaultPoints;
    }

    public int getDefaultPoints() {
        return defaultPoints;
    }
}
