// Demo data, through the same APIs as the website. It can be run again: what exists already is kept.
//   docker compose --profile demo run --rm demo-data
const GATEWAY = process.env.GATEWAY_URL ?? "http://localhost:8089";
const KEYCLOAK = process.env.KEYCLOAK_URL ?? "http://localhost:8180";

const STUDENTS = [
  { username: "student", first: "Student", last: "Demo", level: "4eme annee", style: "VISUAL", hours: 12, skills: ["Java", 4, "SQL", 3] },
  { username: "amira", first: "Amira", last: "Ben Salah", level: "4eme annee", style: "READING_WRITING", hours: 10, skills: ["Java", 5, "Docker", 3] },
  { username: "yassine", first: "Yassine", last: "Trabelsi", level: "3eme annee", style: "KINESTHETIC", hours: 6, skills: ["React", 4, "UI Design", 3] },
  { username: "ines", first: "Ines", last: "Gharbi", level: "3eme annee", style: "VISUAL", hours: 8, skills: ["UI Design", 5, "React", 2] },
  { username: "karim", first: "Karim", last: "Jaziri", level: "5eme annee", style: "AUDITORY", hours: 15, skills: ["Python", 5, "SQL", 4] },
  { username: "salma", first: "Salma", last: "Mansour", level: "5eme annee", style: "KINESTHETIC", hours: 14, skills: ["Python", 4, "Docker", 4] },
];
const SKILLS = { Java: "Backend", SQL: "Backend", Python: "Backend", Docker: "DevOps", React: "Frontend", "UI Design": "Design" };
const ROOMS = [{ name: "A12", capacity: 30, building: "Bloc A" }, { name: "B04", capacity: 12, building: "Bloc B" }];
const COURSES = [
  { title: "Architecture microservices", description: "Concevoir, découper et déployer une application en services.", subject: "Informatique", level: "4eme annee" },
  { title: "Conception d'interfaces", description: "Des besoins des utilisateurs jusqu'aux écrans.", subject: "Design", level: "3eme annee" },
];

async function call(url, { method = "GET", token, json, form } = {}, retries = 12) {
  const answer = await fetch(url, {
    method,
    headers: { ...(token && { Authorization: `Bearer ${token}` }), ...(json && { "Content-Type": "application/json" }) },
    body: json ? JSON.stringify(json) : form && new URLSearchParams(form),
  });
  // Just after the start, a service may not know the address of another one yet (Eureka: up to 30 seconds)
  if (answer.status === 503 && retries > 0) {
    await new Promise((resolve) => setTimeout(resolve, 5000));
    return call(url, { method, token, json, form }, retries - 1);
  }
  const text = await answer.text();
  return { status: answer.status, data: text && answer.headers.get("content-type")?.includes("json") ? JSON.parse(text) : text };
}
async function need(...args) {
  const answer = await call(...args);
  if (answer.status >= 400) throw new Error(`${args[1]?.method ?? "GET"} ${args[0]} -> ${answer.status} ${JSON.stringify(answer.data).slice(0, 200)}`);
  return answer.data;
}
const login = async (realm, client_id, username) =>
  (await need(`${KEYCLOAK}/realms/${realm}/protocol/openid-connect/token`, { method: "POST", form: { grant_type: "password", client_id, username, password: username } })).access_token;

async function waitForServices() {
  const paths = ["/api/skills", "/api/courses", "/api/scheduling/rooms", "/api/cards/programs"];
  for (let attempt = 0; attempt < 60; attempt++) {
    try {
      const token = await login("jobboard", "jobboard-client", "admin");
      const answers = await Promise.all(paths.map((path) => call(GATEWAY + path, { token })));
      if (answers.every((answer) => answer.status === 200)) return token;
      console.log("Waiting for the services:", paths.filter((_, i) => answers[i].status !== 200).join(" "));
    } catch {
      console.log("Waiting for Keycloak and the Gateway");
    }
    await new Promise((resolve) => setTimeout(resolve, 5000));
  }
  throw new Error("The services did not start");
}

async function addMissing(path, wanted, key, token) {
  const existing = await need(GATEWAY + path, { token });
  for (const item of wanted.filter((w) => !existing.some((e) => e[key] === w[key]))) await need(GATEWAY + path, { method: "POST", token, json: item });
  return need(GATEWAY + path, { token });
}

async function createAccounts() {
  const token = await login("master", "admin-cli", "admin");
  const realm = `${KEYCLOAK}/admin/realms/jobboard`;
  const role = await need(`${realm}/roles/STUDENT`, { token });
  for (const s of STUDENTS.filter((s) => s.username !== "student")) {
    const created = await call(`${realm}/users`, {
      method: "POST", token,
      json: { username: s.username, firstName: s.first, lastName: s.last, email: `${s.username}@skilloom.test`, enabled: true, emailVerified: true, credentials: [{ type: "password", value: s.username, temporary: false }] },
    });
    if (created.status === 409) continue;
    const [user] = await need(`${realm}/users?username=${s.username}&exact=true`, { token });
    await need(`${realm}/users/${user.id}/role-mappings/realm`, { method: "POST", token, json: [role] });
  }
}

const admin = await waitForServices();
await createAccounts();
const skills = await addMissing("/api/skills", Object.entries(SKILLS).map(([name, category]) => ({ name, category })), "name", admin);
await addMissing("/api/scheduling/rooms", ROOMS, "name", admin);
const tutor = await login("jobboard", "jobboard-client", "tutor");
const courses = await addMissing("/api/courses", COURSES, "title", tutor);
const course = courses.find((c) => c.title === COURSES[0].title);

for (const s of STUDENTS) {
  const token = await login("jobboard", "jobboard-client", s.username);
  let { status, data: profile } = await call(`${GATEWAY}/api/profiles/me`, { token });
  if (status === 404) {
    profile = await need(`${GATEWAY}/api/profiles`, {
      method: "POST", token,
      json: { firstName: s.first, lastName: s.last, email: `${s.username}@skilloom.test`, academicLevel: s.level, learningStyle: s.style, weeklyHours: s.hours },
    });
    const [first, firstLevel, second, secondLevel] = s.skills;
    const skill = (name, level) => ({ skillId: skills.find((x) => x.name === name).id, level, yearsOfPractice: level - 1 });
    await need(`${GATEWAY}/api/profiles/${profile.id}/skills`, { method: "PUT", token, json: { skills: [skill(first, firstLevel), skill(second, secondLevel)] } });
    await need(`${GATEWAY}/api/scheduling/availabilities`, { method: "POST", token, json: { userId: profile.id, dayOfWeek: "WEDNESDAY", startTime: "14:00:00", endTime: "17:00:00" } });
  }
  const enrolled = await call(`${GATEWAY}/api/courses/${course.id}/enrollments`, { method: "POST", token, json: { studentId: profile.id } });
  if (![201, 409].includes(enrolled.status)) throw new Error(`Enrolment of ${s.username}: ${enrolled.status}`);
  console.log(`${s.first} ${s.last}: login ${s.username} / ${s.username}`);
}
console.log(`Ready. "${course.title}" has ${STUDENTS.length} students: log in as tutor to generate the groups.`);
