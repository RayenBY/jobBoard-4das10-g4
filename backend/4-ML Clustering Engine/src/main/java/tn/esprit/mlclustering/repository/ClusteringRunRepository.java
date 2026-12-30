package tn.esprit.mlclustering.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.RunStatus;

import java.util.Collection;
import java.util.List;

public interface ClusteringRunRepository extends MongoRepository<ClusteringRun, String> {

    /** An id of MongoDB starts with its date of creation: the newest first. */
    List<ClusteringRun> findAllByOrderByIdDesc();

    List<ClusteringRun> findByStatusIn(Collection<RunStatus> statuses);
}
