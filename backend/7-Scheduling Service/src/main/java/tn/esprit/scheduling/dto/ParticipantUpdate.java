package tn.esprit.scheduling.dto;

import tn.esprit.scheduling.model.ParticipationResponse;

// Both fields are optional: a field that is not sent is not changed
public record ParticipantUpdate(ParticipationResponse response, Boolean attended) {}
