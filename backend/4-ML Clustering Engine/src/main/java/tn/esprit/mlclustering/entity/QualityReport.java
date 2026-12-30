package tn.esprit.mlclustering.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/** Quality of the proposed groups. Stored inside the run. A value is null when the profiles do not give it. */
public record QualityReport(

        @Schema(description = "Difference of level between the groups (standard deviation): the lower, the better", example = "0.1")
        Double gpaStdDev,

        @Schema(description = "Share of the skills of the class present in each group, on average", example = "0.91")
        Double skillCoverage
) {
}
