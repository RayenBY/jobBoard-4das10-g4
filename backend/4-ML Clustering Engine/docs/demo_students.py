"""
Creates 12 demo students: their Keycloak accounts (student1/student1 ...) and their profiles in MS2.
Keycloak, Eureka, the Gateway and MS2 must be running.   Usage: python demo_students.py
Can be run again: what already exists is kept.
"""
import json
import urllib.error
import urllib.parse
import urllib.request

KEYCLOAK = "http://localhost:8180"
GATEWAY = "http://localhost:8089"

STUDENTS = [  # first name, last name, level, learning style, hours a week, skills with their level
    ("Amine", "Ben Ali", "5DS", "VISUAL", 12, {"Java": 5, "Spring Boot": 4}),
    ("Lina", "Trabelsi", "5DS", "VISUAL", 10, {"Java": 4, "SQL": 4}),
    ("Yassine", "Gharbi", "5DS", "READING_WRITING", 11, {"Java": 5, "Docker": 3}),
    ("Sarah", "Mansour", "4DS", "VISUAL", 9, {"Java": 4, "Spring Boot": 3}),
    ("Omar", "Jaziri", "3A", "AUDITORY", 5, {"Python": 4, "SQL": 2}),
    ("Ines", "Khelifi", "3A", "AUDITORY", 6, {"Python": 3}),
    ("Mehdi", "Sassi", "3A", "KINESTHETIC", 4, {"Python": 5, "Docker": 1}),
    ("Nour", "Hamdi", "3A", "AUDITORY", 5, {"Python": 3, "SQL": 1}),
    ("Rania", "Cherif", "1A", "KINESTHETIC", 3, {"UML": 2}),
    ("Skander", "Louati", "1A", "KINESTHETIC", 2, {"UML": 1}),
    ("Eya", "Bouzid", "1A", "READING_WRITING", 4, {"UML": 3, "SQL": 1}),
    ("Karim", "Zouari", "1A", "KINESTHETIC", 3, {"UML": 2}),
]


def call(method, url, token=None, body=None, form=None):
    headers = {"Authorization": f"Bearer {token}"} if token else {}
    data = None
    if form:
        data = urllib.parse.urlencode(form).encode()
    elif body is not None:
        data, headers["Content-Type"] = json.dumps(body).encode(), "application/json"
    request = urllib.request.Request(url, data, headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=20) as answer:
            text = answer.read()
            return answer.status, json.loads(text) if text else None
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode()


def login(user, password, realm="jobboard", client="jobboard-client"):
    status, answer = call("POST", f"{KEYCLOAK}/realms/{realm}/protocol/openid-connect/token",
                          form={"grant_type": "password", "client_id": client, "username": user, "password": password})
    if status != 200:
        raise SystemExit(f"Login of {user} refused: {answer}")
    return answer["access_token"]


def expect(result, *accepted):
    status, answer = result
    if status not in accepted:
        raise SystemExit(f"Error {status}: {answer}")
    return answer


def main():
    keycloak_admin = login("admin", "admin", "master", "admin-cli")
    users_url = f"{KEYCLOAK}/admin/realms/jobboard"
    role = expect(call("GET", f"{users_url}/roles/STUDENT", keycloak_admin), 200)

    tutor = login("tutor", "tutor")
    skills = {s["name"]: s["id"] for s in expect(call("GET", f"{GATEWAY}/api/skills", tutor), 200)}
    for name in sorted({name for student in STUDENTS for name in student[5]} - set(skills)):
        skills[name] = expect(call("POST", f"{GATEWAY}/api/skills", tutor, {"name": name}), 201)["id"]

    for number, (first, last, level, style, hours, known) in enumerate(STUDENTS, 1):
        user = f"student{number}"
        email = f"{user}@example.com"
        expect(call("POST", f"{users_url}/users", keycloak_admin, {
            "username": user, "firstName": first, "lastName": last, "email": email, "emailVerified": True, "enabled": True,
            "credentials": [{"type": "password", "value": user, "temporary": False}]}), 201, 409)
        account = expect(call("GET", f"{users_url}/users?exact=true&username={user}", keycloak_admin), 200)[0]["id"]
        expect(call("POST", f"{users_url}/users/{account}/role-mappings/realm", keycloak_admin, [role]), 204)

        token = login(user, user)
        status, profile = call("POST", f"{GATEWAY}/api/profiles", token, {
            # accountId: only for the MS2 without Keycloak. The secured one reads it from the token.
            "accountId": account, "firstName": first, "lastName": last, "email": email, "academicLevel": level, "learningStyle": style, "weeklyHours": hours})
        if status == 409:
            print(f"{user}: the profile already exists")
            continue
        profile = expect((status, profile), 201)
        expect(call("PUT", f"{GATEWAY}/api/profiles/{profile['id']}/skills", token,
                    {"skills": [{"skillId": skills[name], "level": value} for name, value in known.items()]}), 200)
        print(f"{user}: profile {profile['id']} ({first} {last})")


if __name__ == "__main__":
    main()
