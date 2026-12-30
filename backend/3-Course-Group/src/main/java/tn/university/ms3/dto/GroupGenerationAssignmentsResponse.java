package tn.university.ms3.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Proposed student-to-group assignments returned by MS4 after a completed run.")
public record GroupGenerationAssignmentsResponse(
        Long requestId,
        Long courseId,
        String runId,
        String status,
        List<Assignment> assignments) {

    public record Assignment(Long userId, int clusterIndex, int groupIndex, double distance) {
    }
}
