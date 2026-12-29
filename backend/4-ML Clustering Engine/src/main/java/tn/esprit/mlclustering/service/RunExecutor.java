package tn.esprit.mlclustering.service;

import feign.FeignException;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import tn.esprit.mlclustering.client.EngineClient;
import tn.esprit.mlclustering.client.ProfileDTO;
import tn.esprit.mlclustering.entity.ClusterAssignment;
import tn.esprit.mlclustering.entity.ClusteringRun;
import tn.esprit.mlclustering.entity.RunStatus;
import tn.esprit.mlclustering.repository.ClusterAssignmentRepository;
import tn.esprit.mlclustering.repository.ClusteringRunRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** The calculation, in the background: profiles from MS2, groups from the Python engine, result in MongoDB. */
@Service
public class RunExecutor {

    private static final Logger log = LoggerFactory.getLogger(RunExecutor.class);
    private static final Duration TOO_LONG = Duration.ofMinutes(5);

    private final ClusteringRunRepository runs;
    private final ClusterAssignmentRepository assignments;
    private final ProfileService profileService;
    private final EngineClient engine;

    public RunExecutor(ClusteringRunRepository runs, ClusterAssignmentRepository assignments,
                       ProfileService profileService, EngineClient engine) {
        this.runs = runs;
        this.assignments = assignments;
        this.profileService = profileService;
        this.engine = engine;
    }

    @Async
    public void execute(String runId, List<Long> studentIds, String token) {
        ClusteringRun run = runs.findById(runId).orElseThrow();
        run.start();
        runs.save(run);
        try {
            List<ProfileDTO> profiles = readProfiles(studentIds, token);
            EngineClient.Result result = calculate(run, profiles);
            Instant now = Instant.now();
            assignments.saveAll(result.assignments().stream()
                    .map(a -> new ClusterAssignment(null, runId, a.userId(), a.clusterIndex(), a.groupIndex(), a.distance(), now))
                    .toList());
            // Last: when the run is DONE, its groups are already saved
            run.complete(result.k(), result.silhouetteScore(), result.clusters(), result.quality());
        } catch (RunFailedException ex) {
            run.fail(ex.getMessage());
        } catch (RuntimeException ex) {
            log.error("Run {} failed", runId, ex);
            run.fail("Unexpected error during the calculation");
        }
        runs.save(run);
        log.info("Run {} finished: {}", runId, run.getStatus());
    }

    private List<ProfileDTO> readProfiles(List<Long> studentIds, String token) {
        List<ProfileDTO> profiles;
        try {
            profiles = profileService.findProfiles(studentIds, token);
        } catch (FeignException ex) {
            log.warn("MS2 call failed: {}", ex.getMessage());
            throw new RunFailedException(ex.status() == 401 || ex.status() == 403
                    ? "User / Profiling (MS2) refused the token (" + ex.status() + ")"
                    : "User / Profiling (MS2) is unavailable");
        }
        List<Long> missing = new ArrayList<>(studentIds);
        missing.removeAll(profiles.stream().map(ProfileDTO::id).toList());
        if (!missing.isEmpty()) {
            throw new RunFailedException("No profile in MS2 for the students " + missing);
        }
        return profiles;
    }

    private EngineClient.Result calculate(ClusteringRun run, List<ProfileDTO> profiles) {
        try {
            return engine.cluster(EngineClient.request(profiles, run.getGroupCount(), run.getK(), run.getAlgorithm(), run.getCriteria()));
        } catch (FeignException ex) {
            log.warn("Engine call failed: {}", ex.getMessage());
            throw new RunFailedException("The clustering engine is unavailable or failed");
        }
    }

    /** The service stopped during a calculation: the run would stay RUNNING for ever. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    public void failForgottenRuns() {
        try {
            for (ClusteringRun run : runs.findByStatusIn(List.of(RunStatus.PENDING, RunStatus.RUNNING))) {
                Instant createdAt = new ObjectId(run.getId()).getDate().toInstant();
                if (createdAt.isBefore(Instant.now().minus(TOO_LONG))) {
                    run.fail("The calculation was interrupted");
                    runs.save(run);
                }
            }
        } catch (DataAccessException ex) {
            log.warn("MongoDB is unavailable");
        }
    }

    private static class RunFailedException extends RuntimeException {
        RunFailedException(String message) {
            super(message);
        }
    }
}
