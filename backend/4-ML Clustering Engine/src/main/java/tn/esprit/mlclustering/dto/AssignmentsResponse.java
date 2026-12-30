package tn.esprit.mlclustering.dto;

import tn.esprit.mlclustering.entity.ClusterAssignment;
import tn.esprit.mlclustering.entity.RunStatus;

import java.util.List;

public record AssignmentsResponse(String runId, RunStatus status, List<Assignment> assignments) {

    public record Assignment(Long userId, int clusterIndex, int groupIndex, double distance) {
    }

    public static AssignmentsResponse of(String runId, RunStatus status, List<ClusterAssignment> assignments) {
        return new AssignmentsResponse(runId, status, assignments.stream()
                .map(a -> new Assignment(a.userId(), a.clusterIndex(), a.groupIndex(), a.distance())).toList());
    }
}
