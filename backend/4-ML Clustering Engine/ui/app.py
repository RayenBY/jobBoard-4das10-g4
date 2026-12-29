"""Page of the teacher: log in with Keycloak, start a generation, read the proposed groups.
Every call goes through the API Gateway with the token."""
import os
import time

import requests
import streamlit as st

GATEWAY = os.getenv("GATEWAY_URL", "http://localhost:8089")
TOKEN_URL = os.getenv("KEYCLOAK_TOKEN_URL", "http://localhost:8180/realms/jobboard/protocol/openid-connect/token")
RUNS = "/api/ml-clustering/runs"
CRITERIA = {"academicLevel": ("Niveau", 40), "skills": ("Compétences", 40), "learningStyle": ("Style d'apprentissage", 20),
            "weeklyHours": ("Heures par semaine", 0), "interests": ("Centres d'intérêt", 0)}

st.set_page_config(page_title="Génération de groupes", layout="wide")
st.title("Génération de groupes équilibrés")


def call(method, path, **options):
    """Returns the JSON of the answer, or stops the page with a readable error."""
    try:
        answer = requests.request(method, GATEWAY + path, timeout=15,
                                  headers={"Authorization": f"Bearer {st.session_state.token}"}, **options)
    except requests.RequestException:
        st.error("La Gateway ne répond pas.")
        st.stop()
    if answer.status_code == 401:
        st.session_state.pop("token")
        st.warning("Session expirée : reconnectez-vous.")
        st.stop()
    if answer.status_code == 403:
        st.error("Il faut le rôle TUTOR.")
        st.stop()
    if not answer.ok:
        detail = answer.json().get("detail") if "json" in answer.headers.get("Content-Type", "") else None
        st.error(detail or f"Erreur {answer.status_code} : un microservice est arrêté ?")
        st.stop()
    return answer.json()


def login():
    with st.form("login"):
        user = st.text_input("Utilisateur")
        password = st.text_input("Mot de passe", type="password")
        if not st.form_submit_button("Se connecter"):
            return
    try:
        answer = requests.post(TOKEN_URL, timeout=15, data={
            "grant_type": "password", "client_id": "jobboard-client", "username": user, "password": password})
    except requests.RequestException:
        st.error("Keycloak ne répond pas.")
        return
    if answer.ok:
        st.session_state.token = answer.json()["access_token"]
        st.rerun()
    st.error("Utilisateur ou mot de passe incorrect.")


def full_name(profile):
    return f"{profile['firstName']} {profile['lastName']}"


def show(run_id, names):
    run = call("GET", f"{RUNS}/{run_id}")
    with st.spinner("Calcul en cours..."):
        while run["status"] in ("PENDING", "RUNNING"):
            time.sleep(1)
            run = call("GET", f"{RUNS}/{run_id}")
    if run["status"] == "FAILED":
        st.error(run["errorMessage"])
        return

    quality = call("GET", f"{RUNS}/{run_id}/quality")
    clusters = {c["clusterIndex"]: c for c in call("GET", f"{RUNS}/{run_id}/clusters")}
    assignments = call("GET", f"{RUNS}/{run_id}/assignments")["assignments"]

    def number(value, text="{:.2f}"):
        return "-" if value is None else text.format(value)

    left, middle, right = st.columns(3)
    left.metric("Écart de niveau entre les groupes", number(quality["gpaStdDev"]), help="Plus c'est bas, mieux c'est")
    middle.metric("Compétences couvertes par groupe", number(quality["skillCoverage"], "{:.0%}"))
    right.metric("Séparation des profils types", number(run["silhouetteScore"]), help="Silhouette, de -1 à 1")

    st.subheader("Groupes proposés")
    columns = st.columns(min(run["groupCount"], 4))
    for index in range(run["groupCount"]):
        members = [a for a in assignments if a["groupIndex"] == index + 1]
        with columns[index % len(columns)]:
            st.markdown(f"**Groupe {index + 1}**")
            st.dataframe([{"Étudiant": names.get(a["userId"], f"Profil {a['userId']}"),
                           "Profil type": clusters[a["clusterIndex"]]["label"]} for a in members], hide_index=True)

    st.subheader("Profils types")
    st.dataframe([{"Profil type": c["label"], "Étudiants": c["size"]} for c in clusters.values()], hide_index=True)


if "token" not in st.session_state:
    login()
    st.stop()

if st.sidebar.button("Se déconnecter"):
    st.session_state.clear()
    st.rerun()

names = {p["id"]: full_name(p) for p in call("GET", "/api/profiles")}
new, history = st.tabs(["Nouvelle génération", "Historique"])

with new:
    with st.form("run"):
        students = st.multiselect("Étudiants", list(names), default=list(names), format_func=names.get)
        left, right = st.columns(2)
        course = left.number_input("Cours (id)", 1, value=1)
        groups = right.number_input("Nombre de groupes", 1, value=2)
        st.caption("Importance de chaque critère")
        weights = {key: column.number_input(name, 0, 100, default, 5)
                   for column, (key, (name, default)) in zip(st.columns(len(CRITERIA)), CRITERIA.items())}
        started = st.form_submit_button("Générer les groupes")
    if started:
        total = sum(weights.values())
        if not total:
            st.error("Choisissez au moins un critère.")
        else:
            st.session_state.run_id = call("POST", RUNS, json={
                "courseId": course, "studentIds": students, "groupCount": groups,
                "criteria": {key: value / total for key, value in weights.items() if value}})["runId"]
    if "run_id" in st.session_state:
        show(st.session_state.run_id, names)

with history:
    runs = call("GET", RUNS)
    st.dataframe([{"Run": r["runId"], "Cours": r["courseId"], "Groupes": r["groupCount"], "Statut": r["status"],
                   "Début": r["startedAt"], "Erreur": r["errorMessage"]} for r in runs], hide_index=True)
