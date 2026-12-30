package tn.esprit.mlclustering.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** One generation of groups: PENDING, RUNNING, then DONE or FAILED. The profiles of the students are never stored. */
@Document("clustering_runs")
public class ClusteringRun {

    @Id
    private String id;
    private Long courseId;
    private AlgorithmType algorithm;
    /** Number of typical profiles. Null in the request: the engine chooses it. */
    private Integer k;
    private int groupCount;
    private List<String> features;
    private Map<String, Double> criteria;
    private Double silhouetteScore;
    private RunStatus status = RunStatus.PENDING;
    private String errorMessage;
    private Instant startedAt;
    private Instant finishedAt;
    private List<Cluster> clusters = List.of();
    private QualityReport quality;

    protected ClusteringRun() {
        // for MongoDB
    }

    public ClusteringRun(Long courseId, AlgorithmType algorithm, Integer k, int groupCount, Map<String, Double> criteria) {
        this.courseId = courseId;
        this.algorithm = algorithm;
        this.k = k;
        this.groupCount = groupCount;
        this.criteria = criteria;
        // The criteria really used: a weight of 0 ignores the criterion
        this.features = criteria.entrySet().stream().filter(c -> c.getValue() > 0).map(Map.Entry::getKey).sorted().toList();
    }

    public void start() {
        status = RunStatus.RUNNING;
        startedAt = Instant.now();
    }

    public void complete(int k, Double silhouetteScore, List<Cluster> clusters, QualityReport quality) {
        this.k = k;
        this.silhouetteScore = silhouetteScore;
        this.clusters = clusters;
        this.quality = quality;
        status = RunStatus.DONE;
        finishedAt = Instant.now();
    }

    public void fail(String message) {
        errorMessage = message;
        status = RunStatus.FAILED;
        finishedAt = Instant.now();
    }

    public String getId() { return id; }
    public Long getCourseId() { return courseId; }
    public AlgorithmType getAlgorithm() { return algorithm; }
    public Integer getK() { return k; }
    public int getGroupCount() { return groupCount; }
    public List<String> getFeatures() { return features; }
    public Map<String, Double> getCriteria() { return criteria; }
    public Double getSilhouetteScore() { return silhouetteScore; }
    public RunStatus getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public List<Cluster> getClusters() { return clusters; }
    public QualityReport getQuality() { return quality; }
}
