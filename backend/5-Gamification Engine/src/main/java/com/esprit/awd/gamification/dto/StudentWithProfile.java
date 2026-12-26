package com.esprit.awd.gamification.dto;

/**
 * Etudiant vu par deux microservices.
 *
 * @param user         identite, venue de MS2 (appel OpenFeign)
 * @param gamification points, niveau, badges de MS5 ; null si l'etudiant n'a encore aucun point
 */
public record StudentWithProfile(UserProfile user, StudentProfileResponse gamification) {
}
