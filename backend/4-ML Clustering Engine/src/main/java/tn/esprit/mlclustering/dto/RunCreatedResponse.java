package tn.esprit.mlclustering.dto;

import tn.esprit.mlclustering.entity.RunStatus;

public record RunCreatedResponse(String runId, RunStatus status) {
}
