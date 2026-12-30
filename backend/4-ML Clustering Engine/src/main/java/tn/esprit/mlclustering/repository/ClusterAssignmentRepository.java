package tn.esprit.mlclustering.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.mlclustering.entity.ClusterAssignment;

import java.util.List;

public interface ClusterAssignmentRepository extends MongoRepository<ClusterAssignment, String> {

    List<ClusterAssignment> findByRunIdOrderByGroupIndexAscUserIdAsc(String runId);

    void deleteByRunId(String runId);
}
