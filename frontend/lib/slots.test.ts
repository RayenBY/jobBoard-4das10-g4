import assert from "node:assert/strict";
import test from "node:test";
import { commonSlots } from "./slots.ts";
import type { Availability, Day } from "./types.ts";

const free = (userId: number, dayOfWeek: Day, startTime: string, endTime: string): Availability => ({ id: 0, userId, dayOfWeek, startTime, endTime });

test("keeps only the time when everybody is available", () => {
  const all = [free(1, "MONDAY", "08:00:00", "12:00:00"), free(2, "MONDAY", "10:00:00", "14:00:00"), free(1, "FRIDAY", "08:00:00", "10:00:00")];
  assert.deepEqual(commonSlots([1, 2], all), [{ day: "MONDAY", start: "10:00", end: "12:00" }]);
});

test("two slots that only touch are not a common slot", () => {
  assert.deepEqual(commonSlots([1, 2], [free(1, "MONDAY", "08:00:00", "10:00:00"), free(2, "MONDAY", "10:00:00", "12:00:00")]), []);
});

test("a student without availability means no common slot", () => {
  assert.deepEqual(commonSlots([1, 3], [free(1, "MONDAY", "08:00:00", "10:00:00")]), []);
  assert.deepEqual(commonSlots([], []), []);
});
