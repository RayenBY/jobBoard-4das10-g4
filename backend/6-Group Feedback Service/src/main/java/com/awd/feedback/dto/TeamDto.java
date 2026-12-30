package com.awd.feedback.dto;

// Copie partielle de la reponse de MS5 (TeamResponse) : seuls les champs utiles sont lus
public record TeamDto(Long id, String name, int totalPoints) {
}