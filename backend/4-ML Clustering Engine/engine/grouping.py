"""
The grouping algorithm, in the 5 steps of the technical document:
1. prepare   : turn each profile into numbers, with the weights chosen by the teacher
2. cluster   : k-means (or k-prototypes) finds the typical profiles
3. distribute: each group receives in turn one student of each typical profile
4. balance   : swap students while it makes the groups more alike
5. measure   : quality of the proposal
"""
import re
import warnings

import numpy as np
from kmodes.kprototypes import KPrototypes
from sklearn.cluster import KMeans
from sklearn.metrics import silhouette_score

MAX_AUTO_K = 6
SEED = 42  # same request, same result


# ---------- 1. prepare ----------

def level_number(text):
    """'3A', '4DAS10', 'L3' -> 3, 4, 3. A master comes after the 3 years of licence: 'M1' -> 4."""
    match = re.search(r"(M(?:aster)?)?\s*([1-9])", text or "", re.IGNORECASE)
    if not match:
        return None
    return int(match[2]) + (3 if match[1] else 0)


def numeric_column(values):
    """One column between 0 and 1. A student who did not answer gets the average."""
    known = [v for v in values if v is not None]
    if not known:
        return np.zeros((len(values), 1))
    mean = sum(known) / len(known)
    column = np.array([[mean if v is None else v] for v in values], dtype=float)
    spread = column.max() - column.min()
    return (column - column.min()) / spread if spread else column * 0


def table(rows):
    """[{'Java': 0.8}, {'Python': 1}] -> one column per name."""
    names = sorted({name for row in rows for name in row})
    return np.array([[row.get(name, 0.0) for name in names] for row in rows], dtype=float).reshape(len(rows), -1)


def weighted(block, weight):
    """Scales a block so that its share in the distance between two students is its weight."""
    average_distance = 2 * block.var(axis=0).sum()
    return block * np.sqrt(weight / average_distance) if average_distance > 1e-12 else block * 0


def prepare(profiles, criteria):
    """Returns the numeric part and the learning style part (one column per style)."""
    blocks = {
        "academicLevel": numeric_column([level_number(p["academicLevel"]) for p in profiles]),
        "weeklyHours": numeric_column([p["weeklyHours"] for p in profiles]),
        "skills": table([{s["name"]: s["level"] / 5 for s in p["skills"]} for p in profiles]),
        "interests": table([{name: 1.0 for name in p["interests"]} for p in profiles]),
    }
    numbers = np.hstack([weighted(block, criteria.get(name, 0)) for name, block in blocks.items()])
    styles = weighted(table([{p["learningStyle"] or "UNKNOWN": 1.0} for p in profiles]),
                      criteria.get("learningStyle", 0))
    return numbers, styles


# ---------- 2. cluster ----------

def cluster(numbers, styles, k, algorithm):
    if algorithm == "KPROTOTYPES":
        # k-prototypes keeps the style as a category; gamma is the price of two different styles
        category = styles.argmax(axis=1).reshape(-1, 1).astype(str)
        gamma = 2 * float(styles.max()) ** 2
        data = np.hstack([numbers.astype(object), category])
        labels = KPrototypes(n_clusters=k, init="Huang", n_init=5, gamma=gamma, random_state=SEED) \
            .fit_predict(data, categorical=[numbers.shape[1]])
    else:
        labels = KMeans(n_clusters=k, n_init=10, random_state=SEED).fit_predict(np.hstack([numbers, styles]))
    return np.unique(labels, return_inverse=True)[1]  # 0, 1, 2... without a hole


def silhouette(points, labels):
    count = len(set(labels))
    return float(silhouette_score(points, labels)) if 2 <= count < len(points) else None


def find_clusters(numbers, styles, k, algorithm):
    points = np.hstack([numbers, styles])
    different = len(np.unique(points.round(9), axis=0))
    if different < 2:  # everybody has the same profile
        return np.zeros(len(points), dtype=int), None
    largest = min(different, len(points) - 1)
    candidates = [min(k, largest)] if k else range(2, min(MAX_AUTO_K, largest) + 1)
    results = []
    for candidate in candidates:
        with warnings.catch_warnings():
            warnings.simplefilter("ignore")
            labels = cluster(numbers, styles, candidate, algorithm)
        results.append((silhouette(points, labels), labels))
    score, labels = max(results, key=lambda r: -1 if r[0] is None else r[0])
    return labels, score


# ---------- 3. distribute ----------

def distribute(labels, levels, group_count):
    """Like dealing cards: cluster after cluster. The sizes differ by 1 student at most."""
    order = sorted(range(len(labels)), key=lambda i: (labels[i], levels[i], i))
    groups = np.empty(len(labels), dtype=int)
    for turn, student in enumerate(order):
        groups[student] = turn % group_count
    return groups


# ---------- 4. balance ----------

def balance(points, labels, groups, group_count, max_rounds=20):
    """Swaps two students of different groups when it brings the average of the groups closer to the class."""
    # The typical profile counts too, so that a swap does not undo the distribution
    features = np.hstack([points, np.eye(labels.max() + 1)[labels]])
    features = features - features.mean(axis=0)
    sizes = np.bincount(groups, minlength=group_count).astype(float)
    totals = np.array([features[groups == g].sum(axis=0) for g in range(group_count)])
    for _ in range(max_rounds):
        improved = False
        for i in range(len(groups)):
            a = groups[i]
            moves = features - features[i]
            before = (totals[a] ** 2).sum() / sizes[a] ** 2 + (totals[groups] ** 2).sum(axis=1) / sizes[groups] ** 2
            after = ((totals[a] + moves) ** 2).sum(axis=1) / sizes[a] ** 2 \
                + ((totals[groups] - moves) ** 2).sum(axis=1) / sizes[groups] ** 2
            gain = np.where(groups == a, 0, before - after)
            j = int(gain.argmax())
            if gain[j] > 1e-9:
                b = groups[j]
                totals[a] += moves[j]
                totals[b] -= moves[j]
                groups[i], groups[j] = b, a
                improved = True
        if not improved:
            break
    return groups


# ---------- 5. measure ----------

def quality(profiles, groups, group_count):
    levels = [level_number(p["academicLevel"]) for p in profiles]
    skills = [{s["name"] for s in p["skills"]} for p in profiles]
    all_skills = set().union(*skills)
    means, coverage = [], []
    for g in range(group_count):
        members = [i for i in range(len(profiles)) if groups[i] == g]
        known = [levels[i] for i in members if levels[i] is not None]
        if known:
            means.append(sum(known) / len(known))
        if all_skills:
            coverage.append(len(set().union(*(skills[i] for i in members))) / len(all_skills))
    return {
        "gpaStdDev": round(float(np.std(means)), 4) if means else None,
        "skillCoverage": round(float(np.mean(coverage)), 4) if coverage else None,
    }


def most_common(values):
    return max(sorted(set(values)), key=values.count) if values else None


def label(members):
    """A name the teacher understands, such as 'Level 4 - VISUAL - Java'."""
    levels = [n for n in (level_number(p["academicLevel"]) for p in members) if n is not None]
    parts = [f"Level {sum(levels) / len(levels):.1f}".replace(".0", "") if levels else None,
             most_common([p["learningStyle"] for p in members if p["learningStyle"]]),
             most_common([s["name"] for p in members for s in p["skills"]])]
    return " - ".join(p for p in parts if p) or "No information"


def make_groups(profiles, group_count, criteria, k=None, algorithm="KMEANS"):
    numbers, styles = prepare(profiles, criteria)
    points = np.hstack([numbers, styles])
    labels, score = find_clusters(numbers, styles, k, algorithm)
    levels = numeric_column([level_number(p["academicLevel"]) for p in profiles])[:, 0]
    groups = balance(points, labels, distribute(labels, levels, group_count), group_count)

    clusters, distances = [], np.zeros(len(profiles))
    for index in range(labels.max() + 1):
        inside = labels == index
        centroid = points[inside].mean(axis=0)
        distances[inside] = np.linalg.norm(points[inside] - centroid, axis=1)
        clusters.append({
            "clusterIndex": index,
            "label": label([p for p, yes in zip(profiles, inside) if yes]),
            "centroid": [round(float(x), 4) for x in centroid],
            "size": int(inside.sum()),
        })
    return {
        "k": len(clusters),
        "silhouetteScore": None if score is None else round(score, 4),
        "clusters": clusters,
        "assignments": [{
            "userId": p["id"],
            "clusterIndex": int(labels[i]),
            "groupIndex": int(groups[i]) + 1,  # the groups are numbered from 1
            "distance": round(float(distances[i]), 4),
        } for i, p in enumerate(profiles)],
        "quality": quality(profiles, groups, group_count),
    }
