package tn.esprit.mlclustering.dto;

import tn.esprit.mlclustering.entity.AlgorithmType;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.RunStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record RunResponse(
        String runId,
        Long courseId,
        RunStatus status,
        AlgorithmType algorithm,
        Integer k,
        int groupCount,
        Map<String, Double> criteria,
        List<String> features,
        Double silhouetteScore,
        String errorMessage,
        Instant startedAt,
        Instant finishedAt
) {
    public static RunResponse of(ClusteringRun run) {
        return new RunResponse(run.getId(), run.getCourseId(), run.getStatus(), run.getAlgorithm(), run.getK(),
                run.getGroupCount(), run.getCriteria(), run.getFeatures(), run.getSilhouetteScore(),
                run.getErrorMessage(), run.getStartedAt(), run.getFinishedAt());
    }
}
