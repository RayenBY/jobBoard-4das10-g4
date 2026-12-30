package tn.university.ms3.entity;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Current status of an enrollment.", allowableValues = {"ACTIVE", "COMPLETED", "DROPPED"})
public enum EnrollmentStatus { ACTIVE, COMPLETED, DROPPED }
