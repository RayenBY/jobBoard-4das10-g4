// The services send local times without a time zone ("2027-01-12T10:00:00"): they are shown as they are.
const format = (value: string, options: Intl.DateTimeFormatOptions) =>
  new Intl.DateTimeFormat("fr-FR", { timeZone: "UTC", ...options }).format(new Date(value.slice(0, 19) + (value.length > 10 ? "Z" : "T00:00:00Z")));

export const longDate = (value: string) => format(value, { weekday: "long", day: "numeric", month: "long" });
export const shortDate = (value: string) => format(value, { day: "numeric", month: "short", year: "numeric" });
export const time = (value: string) => value.slice(11, 16);

/** The current time in Tunisia, written like the services do, so that both can be compared as text. */
export const localNow = () => new Date().toLocaleString("sv-SE", { timeZone: "Africa/Tunis" }).replace(" ", "T");
