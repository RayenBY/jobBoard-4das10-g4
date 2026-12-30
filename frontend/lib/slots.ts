import type { Availability, Day } from "./types.ts";

export type Slot = { day: Day; start: string; end: string };

/** The time slots when every given student is available. Empty if one of them has given no availability. */
export function commonSlots(userIds: number[], availabilities: Availability[]): Slot[] {
  if (userIds.length === 0) return [];
  const slotsOf = (id: number): Slot[] =>
    availabilities
      .filter((a) => a.userId === id)
      .map((a) => ({ day: a.dayOfWeek, start: a.startTime.slice(0, 5), end: a.endTime.slice(0, 5) }));

  return userIds.slice(1).reduce(
    (common, id) =>
      common.flatMap((a) =>
        slotsOf(id)
          .filter((b) => b.day === a.day)
          .map((b) => ({ day: a.day, start: a.start > b.start ? a.start : b.start, end: a.end < b.end ? a.end : b.end }))
          .filter((slot) => slot.start < slot.end),
      ),
    slotsOf(userIds[0]),
  );
}
