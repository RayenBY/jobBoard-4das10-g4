package tn.esprit.scheduling.dto;

// Only the fields MS7 needs; the other JSON fields sent by MS2 are ignored
public record ProfileDto(Long id, String firstName, String lastName, String email) {}