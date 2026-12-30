package tn.esprit.mlclustering.entity;

public enum RunStatus {
    PENDING,
    RUNNING,
    DONE,
    FAILED;

    public boolean isFinished() {
        return this == DONE || this == FAILED;
    }
}
