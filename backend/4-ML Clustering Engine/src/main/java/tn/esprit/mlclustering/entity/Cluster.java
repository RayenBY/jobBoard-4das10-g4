package tn.esprit.mlclustering.entity;

import java.util.List;

/** A typical profile found by the engine. Stored inside the run. */
public record Cluster(int clusterIndex, String label, List<Double> centroid, int size) {
}
