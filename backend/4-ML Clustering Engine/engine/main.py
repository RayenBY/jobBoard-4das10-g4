"""HTTP door of the engine. Private: only the Spring Boot service of MS4 calls it."""
from typing import Literal

from fastapi import FastAPI
from pydantic import BaseModel, Field

from grouping import make_groups

app = FastAPI(title="MS4 clustering engine")


class Skill(BaseModel):
    name: str
    level: int = 1


class Profile(BaseModel):
    id: int
    academicLevel: str | None = None
    learningStyle: str | None = None
    weeklyHours: int | None = None
    skills: list[Skill] = []
    interests: list[str] = []


class ClusterRequest(BaseModel):
    profiles: list[Profile] = Field(min_length=3)
    groupCount: int = Field(ge=1)
    k: int | None = Field(default=None, ge=2)
    algorithm: Literal["KMEANS", "KPROTOTYPES"] = "KMEANS"
    criteria: dict[str, float]


@app.get("/health")
def health():
    return {"status": "UP"}


@app.post("/cluster")
def cluster(request: ClusterRequest):
    return make_groups([p.model_dump() for p in request.profiles], request.groupCount,
                       request.criteria, request.k, request.algorithm)
