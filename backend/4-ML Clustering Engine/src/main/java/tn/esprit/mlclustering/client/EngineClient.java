package tn.esprit.mlclustering.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tn.esprit.mlclustering.entity.AlgorithmType;
import tn.esprit.mlclustering.entity.Cluster;
import tn.esprit.mlclustering.entity.QualityReport;

import java.util.List;
import java.util.Map;

/** The Python engine. Not a microservice: it is part of MS4, so it has a fixed address and is not in Eureka. */
@FeignClient(name = "clustering-engine", url = "${clustering-engine.url}")
public interface EngineClient {

    @PostMapping("/cluster")
    Result cluster(@RequestBody Request request);

    record Request(List<Profile> profiles, int groupCount, Integer k, AlgorithmType algorithm, Map<String, Double> criteria) {
    }

    record Profile(Long id, String academicLevel, String learningStyle, Integer weeklyHours,
                   List<ProfileDTO.Skill> skills, List<String> interests) {

        static Profile of(ProfileDTO p) {
            return new Profile(p.id(), p.academicLevel(), p.learningStyle(), p.weeklyHours(),
                    p.skills() == null ? List.of() : p.skills(),
                    p.interests() == null ? List.of() : p.interests().stream().map(ProfileDTO.Interest::name).toList());
        }
    }

    record Result(int k, Double silhouetteScore, List<Cluster> clusters, List<Assignment> assignments, QualityReport quality) {
    }

    record Assignment(Long userId, int clusterIndex, int groupIndex, double distance) {
    }

    static Request request(List<ProfileDTO> profiles, int groupCount, Integer k, AlgorithmType algorithm, Map<String, Double> criteria) {
        return new Request(profiles.stream().map(Profile::of).toList(), groupCount, k, algorithm, criteria);
    }
}
