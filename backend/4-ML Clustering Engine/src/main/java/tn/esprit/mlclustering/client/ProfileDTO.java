package tn.esprit.mlclustering.client;

import java.util.List;

/** The part of a profile of MS2 needed by the calculation. No name, no email: MS4 does not need them. */
public record ProfileDTO(
        Long id,
        String academicLevel,
        String learningStyle,
        Integer weeklyHours,
        List<Skill> skills,
        List<Interest> interests
) {
    public record Skill(String name, int level) {
    }

    public record Interest(String name) {
    }
}
