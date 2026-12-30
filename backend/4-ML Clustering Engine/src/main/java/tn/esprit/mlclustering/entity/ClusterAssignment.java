package tn.esprit.mlclustering.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/** The proposed group of one student. userId is the id of a profile of MS2. */
@Document("cluster_assignments")
public record ClusterAssignment(
        @Id String id,
        String runId,
        Long userId,
        int clusterIndex,
        int groupIndex,
        double distance,
        Instant assignedAt
) {
}
