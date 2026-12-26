package com.esprit.awd.gamification.dto;

/** Profil renvoye par MS2 (user-service) pour GET /api/profiles/{id} : seules les cles utiles sont reprises. */
public record UserProfile(Long id, String firstName, String lastName, String email,
                          String avatarUrl, String academicLevel) {
}
