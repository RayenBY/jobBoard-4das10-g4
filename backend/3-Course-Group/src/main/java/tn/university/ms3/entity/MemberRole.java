package tn.university.ms3.entity;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Role assigned to a user within a study group.", allowableValues = {"OWNER", "MEMBER"})
public enum MemberRole { OWNER, MEMBER }
