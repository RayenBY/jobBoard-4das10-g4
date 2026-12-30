import random
import time

import numpy as np
import pytest
from fastapi.testclient import TestClient

from grouping import level_number, make_groups, quality
from main import app

WEIGHTS = {"academicLevel": 0.4, "skills": 0.4, "learningStyle": 0.2}
STYLES = ["VISUAL", "AUDITORY", "READING_WRITING", "KINESTHETIC"]


def student(i, level="4DAS", style="VISUAL", skills=("Java",)):
    return {"id": i, "academicLevel": level, "learningStyle": style, "weeklyHours": 5,
            "skills": [{"name": s, "level": 3} for s in skills], "interests": []}


def two_kinds(n):
    """Half strong Java students, half beginners in Python."""
    return [student(i, "5A", "VISUAL", ["Java", "Spring"]) if i % 2 else student(i, "1A", "AUDITORY", ["Python"])
            for i in range(1, n + 1)]


def random_class(n, seed=1):
    r = random.Random(seed)
    return [student(i, f"{r.randint(1, 5)}A", r.choice(STYLES), r.sample(["Java", "Python", "SQL", "Docker", "UML"], 2))
            for i in range(1, n + 1)]


def sizes(result, group_count):
    return np.bincount([a["groupIndex"] for a in result["assignments"]], minlength=group_count + 1)[1:]


@pytest.mark.parametrize("text,expected", [("4DAS10", 4), ("3A", 3), ("L3", 3), ("M1", 4), ("Master 2", 5),
                                           ("ING2", 2), ("Licence", None), ("", None), (None, None)])
def test_level_number(text, expected):
    assert level_number(text) == expected


@pytest.mark.parametrize("algorithm", ["KMEANS", "KPROTOTYPES"])
def test_finds_the_two_kinds_and_mixes_them(algorithm):
    result = make_groups(two_kinds(8), 2, WEIGHTS, algorithm=algorithm)
    assert result["k"] == 2
    assert result["silhouetteScore"] > 0.9
    for group in (1, 2):
        kinds = [a["clusterIndex"] for a in result["assignments"] if a["groupIndex"] == group]
        assert sorted(kinds) == [0, 0, 1, 1]
    assert result["quality"] == {"gpaStdDev": 0.0, "skillCoverage": 1.0}


@pytest.mark.parametrize("algorithm", ["KMEANS", "KPROTOTYPES"])
@pytest.mark.parametrize("n,group_count", [(3, 1), (3, 3), (10, 3), (31, 6)])
def test_everybody_has_one_group_of_a_fair_size(n, group_count, algorithm):
    result = make_groups(random_class(n), group_count, WEIGHTS, algorithm=algorithm)
    assert [a["userId"] for a in result["assignments"]] == list(range(1, n + 1))
    assert sizes(result, group_count).max() - sizes(result, group_count).min() <= 1
    assert sum(c["size"] for c in result["clusters"]) == n


def test_better_than_random_groups():
    profiles = random_class(40)
    ours = make_groups(profiles, 8, WEIGHTS)["quality"]["gpaStdDev"]
    r = np.random.default_rng(0)
    chance = np.mean([quality(profiles, r.permutation(np.arange(40) % 8), 8)["gpaStdDev"] for _ in range(200)])
    assert ours < chance / 2


def test_the_number_of_clusters_can_be_chosen():
    assert make_groups(random_class(20), 4, WEIGHTS, k=5)["k"] == 5


def test_a_weight_of_zero_ignores_the_criterion():
    profiles = [student(i, "4A", STYLES[i % 4]) for i in range(1, 9)]
    result = make_groups(profiles, 2, {"academicLevel": 1.0})
    assert result["k"] == 1 and result["silhouetteScore"] is None


@pytest.mark.parametrize("algorithm", ["KMEANS", "KPROTOTYPES"])
def test_empty_or_identical_profiles_do_not_crash(algorithm):
    empty = [{"id": i, "academicLevel": None, "learningStyle": None, "weeklyHours": None, "skills": [], "interests": []}
             for i in range(1, 6)]
    result = make_groups(empty, 2, WEIGHTS, k=3, algorithm=algorithm)
    assert sorted(sizes(result, 2)) == [2, 3]
    assert result["quality"] == {"gpaStdDev": None, "skillCoverage": None}


def test_same_request_same_result():
    assert make_groups(random_class(20), 4, WEIGHTS) == make_groups(random_class(20), 4, WEIGHTS)


def test_a_whole_year_group_is_fast():
    start = time.time()
    make_groups(random_class(300), 60, WEIGHTS)
    assert time.time() - start < 15


def test_http():
    client = TestClient(app)
    assert client.get("/health").json() == {"status": "UP"}
    body = {"profiles": two_kinds(6), "groupCount": 2, "criteria": WEIGHTS}
    assert len(client.post("/cluster", json=body).json()["assignments"]) == 6
    assert client.post("/cluster", json=body | {"k": 1}).status_code == 422
