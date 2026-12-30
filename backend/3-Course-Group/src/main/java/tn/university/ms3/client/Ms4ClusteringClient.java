package tn.university.ms3.client;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.university.ms3.config.FeignAuthConfig;

@FeignClient(name = "ml-clustering-service", configuration = FeignAuthConfig.class)
public interface Ms4ClusteringClient {

    @PostMapping("/api/ml-clustering/runs")
    RunCreatedResponse createRun(@RequestBody RunRequest request);

    @GetMapping("/api/ml-clustering/runs/{runId}")
    RunStatusResponse getRun(@PathVariable("runId") String runId);

    @GetMapping("/api/ml-clustering/runs/{runId}/assignments")
    AssignmentsResponse getAssignments(@PathVariable("runId") String runId);

    record RunRequest(
            Long courseId,
            List<Long> studentIds,
            Integer groupCount,
            Map<String, Double> criteria,
            Integer k,
            String algorithm) {
    }

    record RunCreatedResponse(String runId, String status) {
    }

    record RunStatusResponse(
            String runId,
            Long courseId,
            String status,
            String algorithm,
            Integer k,
            int groupCount,
            Map<String, Double> criteria,
            List<String> features,
            Double silhouetteScore,
            String errorMessage,
            Instant startedAt,
            Instant finishedAt) {
    }

    record AssignmentsResponse(String runId, String status, List<Assignment> assignments) {
    }

    record Assignment(Long userId, int clusterIndex, int groupIndex, double distance) {
    }
}
